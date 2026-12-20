package com.example.features.activity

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.data.local.db.ActivityCategoryEntity
import com.example.core.data.local.db.ActivityCheckInEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RosePulse
import com.example.ui.theme.SolarAmber

@Composable
fun statusAccentColor(state: CalendarDayState): Color = when (state) {
    CalendarDayState.COMPLETED -> AuroraMint
    CalendarDayState.PARTIAL -> SolarAmber
    CalendarDayState.MISSED -> RosePulse
    CalendarDayState.PENDING -> NeonCyan
    CalendarDayState.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityDateDetailAndEditorCard(
    category: ActivityCategoryEntity,
    dateKey: String,
    todayKey: String,
    accent: Color,
    checkIn: ActivityCheckInEntity?,
    customFieldNames: List<String>,
    isEditing: Boolean,
    onSetEditing: (Boolean) -> Unit,
    onSave: (
        status: String,
        hours: Double?,
        earnings: Double?,
        notes: String?,
        payload: ActivityMetricsPayload
    ) -> Unit,
    onDeleteRecord: () -> Unit,
    onUpdateCustomFieldNames: (List<String>) -> Unit,
    onJumpToToday: () -> Unit
) {
    val dayState = ActivityCalendarEngine.resolveDayState(dateKey, todayKey, checkIn)
    val stateColor = statusAccentColor(dayState)
    val metrics = remember(checkIn?.metricsJson) { ActivityMetricsCodec.decode(checkIn?.metricsJson) }
    val displayDate = remember(dateKey) { ActivityCalendarEngine.formatFullDateDisplay(dateKey) }
    val isFuture = dateKey > todayKey

    var showFieldConfigurator by remember(category.id) { mutableStateOf(false) }

    LiquidGlassCard(
        highlightColor = stateColor,
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calendar_date_detail_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = dateKey,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(stateColor.copy(alpha = 0.18f))
                        .border(1.dp, stateColor.copy(alpha = 0.65f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = dayState.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = stateColor
                    )
                }
            }

            if (isFuture) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Upcoming Date",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Future dates stay marked as upcoming and are never counted as missed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onJumpToToday,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Today")
                    }
                }
            } else if (!isEditing) {
                // Inspection Mode
                if (checkIn == null) {
                    val emptyMsg = if (dayState == CalendarDayState.MISSED) {
                        "No activity check-in was logged for this past date."
                    } else {
                        "Today is still pending. Log your progress or completed details anytime."
                    }
                    Text(
                        text = emptyMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    CheckInSavedSummaryBlock(
                        category = category,
                        checkIn = checkIn,
                        metrics = metrics,
                        customFieldNames = customFieldNames,
                        accent = accent
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onSetEditing(true) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_edit_record_btn")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when {
                                checkIn != null -> "Edit / Correct Record"
                                dayState == CalendarDayState.MISSED -> "Add Missed Check-In"
                                else -> "Log Progress"
                            }
                        )
                    }
                    if (checkIn != null) {
                        OutlinedButton(
                            onClick = onDeleteRecord,
                            shape = CircleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calendar_clear_record_btn")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear record",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            } else {
                // Inline Rich Editor Mode
                ActivityRichInlineEditor(
                    category = category,
                    dateKey = dateKey,
                    accent = accent,
                    existing = checkIn,
                    existingMetrics = metrics,
                    customFieldNames = customFieldNames,
                    showFieldConfigurator = showFieldConfigurator,
                    onToggleFieldConfigurator = { showFieldConfigurator = !showFieldConfigurator },
                    onUpdateCustomFieldNames = onUpdateCustomFieldNames,
                    onSave = onSave,
                    onCancel = { onSetEditing(false) }
                )
            }
        }
    }
}

@Composable
private fun CheckInSavedSummaryBlock(
    category: ActivityCategoryEntity,
    checkIn: ActivityCheckInEntity,
    metrics: ActivityMetricsPayload,
    customFieldNames: List<String>,
    accent: Color
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
            .padding(12.dp)
    ) {
        when (category.categoryType) {
            "WORK" -> {
                MetricDetailRow("Hours Worked", checkIn.hours?.let { "${it}h" } ?: "Not logged", accent)
                MetricDetailRow(
                    "Earnings",
                    checkIn.earnings?.let { "₹${it.toInt()} (Finance synced)" } ?: "₹0",
                    AuroraMint
                )
                if (metrics.workDetails.isNotBlank()) {
                    MetricDetailRow("Work Details", metrics.workDetails, accent)
                }
                if (metrics.focusScore != null) {
                    MetricDetailRow("Focus Rating", "${metrics.focusScore}/10", accent)
                }
            }
            "GYM" -> {
                val mins = metrics.workoutDurationMinutes ?: checkIn.hours?.let { (it * 60).toInt() }
                MetricDetailRow("Workout Duration", mins?.let { "$it min" } ?: "Not logged", accent)
                if (metrics.exercises.isNotBlank()) {
                    MetricDetailRow("Exercises", metrics.exercises, accent)
                }
                MetricDetailRow("Protein Intake", metrics.proteinGrams?.let { "${it}g" } ?: "Not logged", AuroraMint)
                MetricDetailRow("Hydration", metrics.hydrationLiters?.let { "${it}L" } ?: "Not logged", NeonCyan)
            }
            "SKINCARE" -> {
                MetricDetailRow(
                    "Morning Routine",
                    if (metrics.morningRoutineDone) "Completed ✓" else "Skipped",
                    if (metrics.morningRoutineDone) AuroraMint else RosePulse
                )
                MetricDetailRow(
                    "Evening Routine",
                    if (metrics.eveningRoutineDone) "Completed ✓" else "Skipped",
                    if (metrics.eveningRoutineDone) AuroraMint else RosePulse
                )
                if (metrics.productsUsed.isNotBlank()) {
                    MetricDetailRow("Products Used", metrics.productsUsed, accent)
                }
            }
            "SKILL" -> {
                if (metrics.skillPracticed.isNotBlank()) {
                    MetricDetailRow("Skill Practiced", metrics.skillPracticed, accent)
                }
                val mins = metrics.timeSpentMinutes ?: checkIn.hours?.let { (it * 60).toInt() }
                MetricDetailRow("Time Spent", mins?.let { "$it min" } ?: "Not logged", accent)
                MetricDetailRow(
                    "Progress",
                    metrics.progressPercent?.let { "$it%" } ?: metrics.progressNotes.ifBlank { "Logged" },
                    AuroraMint
                )
                if (metrics.progressNotes.isNotBlank() && metrics.progressPercent != null) {
                    MetricDetailRow("Milestone Notes", metrics.progressNotes, accent)
                }
            }
            else -> {
                if ((checkIn.hours ?: 0.0) > 0.0) {
                    MetricDetailRow("Time Spent", "${checkIn.hours}h", accent)
                }
                val allKeys = (customFieldNames + metrics.customFields.keys).distinct()
                var anyCustomPrinted = false
                allKeys.forEach { field ->
                    val value = metrics.customFields[field].orEmpty()
                    if (value.isNotBlank()) {
                        anyCustomPrinted = true
                        MetricDetailRow(field, value, accent)
                    }
                }
                if (!anyCustomPrinted && (checkIn.hours ?: 0.0) <= 0.0 && checkIn.notes.isNullOrBlank()) {
                    Text(
                        text = "Checked in as ${checkIn.status}. Tap Edit to record custom field details.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (!checkIn.notes.isNullOrBlank()) {
            MetricDetailRow("Notes", checkIn.notes, MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun MetricDetailRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = accent,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityRichInlineEditor(
    category: ActivityCategoryEntity,
    dateKey: String,
    accent: Color,
    existing: ActivityCheckInEntity?,
    existingMetrics: ActivityMetricsPayload,
    customFieldNames: List<String>,
    showFieldConfigurator: Boolean,
    onToggleFieldConfigurator: () -> Unit,
    onUpdateCustomFieldNames: (List<String>) -> Unit,
    onSave: (
        status: String,
        hours: Double?,
        earnings: Double?,
        notes: String?,
        payload: ActivityMetricsPayload
    ) -> Unit,
    onCancel: () -> Unit
) {
    var status by remember(dateKey, existing) {
        mutableStateOf(existing?.status ?: "COMPLETED")
    }
    var notes by remember(dateKey, existing) {
        mutableStateOf(existing?.notes.orEmpty())
    }

    // Work states
    var workHours by remember(dateKey, existing) {
        mutableStateOf(existing?.hours?.toString().orEmpty())
    }
    var workEarnings by remember(dateKey, existing) {
        mutableStateOf(existing?.earnings?.toString().orEmpty())
    }
    var workDetails by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.workDetails)
    }
    var focusScoreText by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.focusScore?.toString().orEmpty())
    }

    // Gym states
    var gymExercises by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.exercises)
    }
    var gymDurationMin by remember(dateKey, existing, existingMetrics) {
        mutableStateOf(
            (existingMetrics.workoutDurationMinutes ?: existing?.hours?.let { (it * 60).toInt() })
                ?.toString().orEmpty()
        )
    }
    var gymProtein by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.proteinGrams?.toString().orEmpty())
    }
    var gymHydration by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.hydrationLiters?.toString().orEmpty())
    }

    // Skin Care states
    var skinMorning by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.morningRoutineDone)
    }
    var skinEvening by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.eveningRoutineDone)
    }
    var skinProducts by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.productsUsed)
    }

    // Skill Development states
    var skillName by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.skillPracticed)
    }
    var skillMinutes by remember(dateKey, existing, existingMetrics) {
        mutableStateOf(
            (existingMetrics.timeSpentMinutes ?: existing?.hours?.let { (it * 60).toInt() })
                ?.toString().orEmpty()
        )
    }
    var skillProgressPct by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.progressPercent?.toString().orEmpty())
    }
    var skillProgressNotes by remember(dateKey, existingMetrics) {
        mutableStateOf(existingMetrics.progressNotes)
    }

    // Custom / Planning states
    var customHours by remember(dateKey, existing) {
        mutableStateOf(existing?.hours?.toString().orEmpty())
    }
    val customFieldValues = remember(dateKey, existingMetrics, customFieldNames) {
        mutableStateMapOf<String, String>().apply {
            customFieldNames.forEach { put(it, existingMetrics.customFields[it].orEmpty()) }
            existingMetrics.customFields.forEach { (k, v) -> if (!containsKey(k)) put(k, v) }
        }
    }
    var newCustomFieldLabel by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Day Status",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("COMPLETED", "PARTIAL", "MISSED", "PENDING").forEach { option ->
                LiquidGlassPill(
                    label = option,
                    selected = status == option,
                    onClick = { status = option }
                )
            }
        }

        when (category.categoryType) {
            "WORK" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = workHours,
                        onValueChange = { workHours = it },
                        label = { Text("Working Hours") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calendar_work_hours_input")
                    )
                    OutlinedTextField(
                        value = workEarnings,
                        onValueChange = { workEarnings = it },
                        label = { Text("Earnings (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calendar_work_earnings_input")
                    )
                }
                OutlinedTextField(
                    value = workDetails,
                    onValueChange = { workDetails = it },
                    label = { Text("Work Details / Tasks Completed") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = focusScoreText,
                    onValueChange = { focusScoreText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Focus Score (1–10)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            "GYM" -> {
                OutlinedTextField(
                    value = gymExercises,
                    onValueChange = { gymExercises = it },
                    label = { Text("Exercises & Sets (e.g. Bench, Squats)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_gym_exercises_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gymDurationMin,
                        onValueChange = { gymDurationMin = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duration (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gymProtein,
                        onValueChange = { gymProtein = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gymHydration,
                        onValueChange = { gymHydration = it },
                        label = { Text("Water (L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            "SKINCARE" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .clickable { skinMorning = !skinMorning }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("AM Routine", style = MaterialTheme.typography.labelLarge)
                        Switch(checked = skinMorning, onCheckedChange = { skinMorning = it })
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .clickable { skinEvening = !skinEvening }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("PM Routine", style = MaterialTheme.typography.labelLarge)
                        Switch(checked = skinEvening, onCheckedChange = { skinEvening = it })
                    }
                }
                OutlinedTextField(
                    value = skinProducts,
                    onValueChange = { skinProducts = it },
                    label = { Text("Products Applied (Cleanser, SPF, Serum...)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_skincare_products_input")
                )
            }

            "SKILL" -> {
                OutlinedTextField(
                    value = skillName,
                    onValueChange = { skillName = it },
                    label = { Text("Practiced Skill / Topic") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_skill_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = skillMinutes,
                        onValueChange = { skillMinutes = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Time Spent (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = skillProgressPct,
                        onValueChange = { skillProgressPct = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Progress %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = skillProgressNotes,
                    onValueChange = { skillProgressNotes = it },
                    label = { Text("Progress & Breakthroughs") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${category.name} Fields",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = onToggleFieldConfigurator,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showFieldConfigurator) "Done" else "Configure Fields")
                    }
                }

                if (showFieldConfigurator) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                            .padding(10.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            customFieldNames.forEach { field ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f))
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(field, style = MaterialTheme.typography.labelMedium)
                                    IconButton(
                                        onClick = {
                                            onUpdateCustomFieldNames(customFieldNames.filter { it != field })
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove $field", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = newCustomFieldLabel,
                                onValueChange = { newCustomFieldLabel = it },
                                label = { Text("Add Field Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val trimmed = newCustomFieldLabel.trim()
                                    if (trimmed.isNotBlank()) {
                                        onUpdateCustomFieldNames((customFieldNames + trimmed).distinct())
                                        customFieldValues[trimmed] = customFieldValues[trimmed].orEmpty()
                                        newCustomFieldLabel = ""
                                    }
                                },
                                enabled = newCustomFieldLabel.isNotBlank(),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add custom field")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customHours,
                    onValueChange = { customHours = it },
                    label = { Text("Hours Spent (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                customFieldNames.forEach { fieldName ->
                    OutlinedTextField(
                        value = customFieldValues[fieldName].orEmpty(),
                        onValueChange = { customFieldValues[fieldName] = it },
                        label = { Text(fieldName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Daily Notes / Reflections") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = CircleShape,
                modifier = Modifier
                    .weight(0.4f)
                    .minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    when (category.categoryType) {
                        "WORK" -> {
                            onSave(
                                status,
                                workHours.toDoubleOrNull(),
                                workEarnings.toDoubleOrNull(),
                                notes,
                                existingMetrics.copy(
                                    workDetails = workDetails.trim(),
                                    focusScore = focusScoreText.toIntOrNull()?.coerceIn(1, 10)
                                )
                            )
                        }
                        "GYM" -> {
                            val dur = gymDurationMin.toIntOrNull()
                            val derivedHours = dur?.let { (it / 60.0) }
                            onSave(
                                status,
                                derivedHours,
                                null,
                                notes,
                                existingMetrics.copy(
                                    exercises = gymExercises.trim(),
                                    workoutDurationMinutes = dur,
                                    proteinGrams = gymProtein.toIntOrNull(),
                                    hydrationLiters = gymHydration.toDoubleOrNull()
                                )
                            )
                        }
                        "SKINCARE" -> {
                            val resolvedStatus = if (status == "COMPLETED" && (skinMorning xor skinEvening)) {
                                // Respect explicit status if user picked COMPLETED, or allow manual override
                                status
                            } else status
                            onSave(
                                resolvedStatus,
                                null,
                                null,
                                notes,
                                existingMetrics.copy(
                                    morningRoutineDone = skinMorning,
                                    eveningRoutineDone = skinEvening,
                                    productsUsed = skinProducts.trim()
                                )
                            )
                        }
                        "SKILL" -> {
                            val mins = skillMinutes.toIntOrNull()
                            val derivedHours = mins?.let { (it / 60.0) }
                            onSave(
                                status,
                                derivedHours,
                                null,
                                notes,
                                existingMetrics.copy(
                                    skillPracticed = skillName.trim(),
                                    timeSpentMinutes = mins,
                                    progressPercent = skillProgressPct.toIntOrNull()?.coerceIn(0, 100),
                                    progressNotes = skillProgressNotes.trim()
                                )
                            )
                        }
                        else -> {
                            val cleanedMap = customFieldValues.entries
                                .filter { it.key.isNotBlank() && it.value.isNotBlank() }
                                .associate { it.key to it.value.trim() }
                            onSave(
                                status,
                                customHours.toDoubleOrNull(),
                                null,
                                notes,
                                existingMetrics.copy(customFields = cleanedMap)
                            )
                        }
                    }
                    onCancel()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier
                    .weight(0.6f)
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_save_record_btn")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Record")
            }
        }
    }
}
