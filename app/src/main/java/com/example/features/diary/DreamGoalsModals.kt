package com.example.features.diary

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.data.local.db.DreamGoalEntity
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DreamGoalEditorDialog(
    existing: DreamGoalEntity?,
    onSave: (
        title: String,
        description: String,
        imageUri: String?,
        targetDateKey: String?,
        category: String,
        status: String,
        progressPercent: Int,
        isPinned: Boolean,
        priority: Int,
        milestones: List<DreamMilestone>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var imageUri by remember(existing?.id) { mutableStateOf(existing?.imageUri) }
    var targetDateKey by remember(existing?.id) { mutableStateOf(existing?.targetDateKey.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: DREAM_GOAL_CATEGORIES.first()) }
    var status by remember(existing?.id) { mutableStateOf(existing?.status ?: DreamStatus.ACTIVE.key) }
    var progress by remember(existing?.id) { mutableIntStateOf(existing?.progressPercent ?: 0) }
    var isPinned by remember(existing?.id) { mutableStateOf(existing?.isPinned ?: false) }
    var priority by remember(existing?.id) { mutableIntStateOf(existing?.priority ?: DreamPriority.MEDIUM.level) }
    val milestones = remember(existing?.id) {
        mutableStateListOf<DreamMilestone>().apply {
            addAll(DreamGoalsLogic.decodeMilestones(existing?.milestonesJson))
        }
    }
    var newMilestoneText by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri.toString()
        }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        if (targetDateKey.isNotBlank()) {
            runCatching { sdf.parse(targetDateKey) }.getOrNull()?.let { cal.time = it }
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply { set(year, month, day) }
                targetDateKey = sdf.format(picked.time)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (existing == null) "Create Dream Goal" else "Edit Dream Goal",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close dialog")
                    }
                }

                // Cover image picker
                if (!imageUri.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        AsyncImage(
                            model = imageUri,
                            contentDescription = "Dream goal cover image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = CircleShape
                            ) {
                                Text("Change")
                            }
                            IconButton(
                                onClick = { imageUri = null },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove cover image")
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dream_goal_pick_image_btn")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Inspiration Cover Image")
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Dream / Goal Title") },
                    placeholder = { Text("e.g., Build Independent SaaS & World Travel") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dream_goal_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Vision & Why It Matters") },
                    placeholder = { Text("Describe the outcome you are building toward...") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .testTag("dream_goal_desc_input")
                )

                // Target Date row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = targetDateKey,
                        onValueChange = { targetDateKey = it },
                        label = { Text("Target Date (yyyy-MM-dd)") },
                        placeholder = { Text("Optional") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { openDatePicker() },
                        shape = CircleShape,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = "Pick target date", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pick")
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DREAM_GOAL_CATEGORIES.forEach { cat ->
                        LiquidGlassPill(
                            label = cat,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }

                Text("Priority", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DreamPriority.entries.forEach { p ->
                        LiquidGlassPill(
                            label = p.label,
                            selected = priority == p.level,
                            onClick = { priority = p.level },
                            accentColor = parseHexColor(p.accentHex, MaterialTheme.colorScheme.primary)
                        )
                    }
                }

                Text("Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DreamStatus.entries.forEach { s ->
                        LiquidGlassPill(
                            label = s.label,
                            selected = status == s.key,
                            onClick = { status = s.key }
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Completion Progress", style = MaterialTheme.typography.labelLarge)
                        Text("$progress%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = progress.toFloat(),
                        onValueChange = { progress = it.roundToInt().coerceIn(0, 100) },
                        valueRange = 0f..100f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin to top of Dream Goals", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }

                HorizontalDivider()

                Text("Milestones & Steps (${milestones.size})", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newMilestoneText,
                        onValueChange = { newMilestoneText = it },
                        placeholder = { Text("Add smaller step...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = newMilestoneText.trim()
                            if (clean.isNotEmpty()) {
                                milestones += DreamMilestone(
                                    id = UUID.randomUUID().toString(),
                                    title = clean,
                                    completed = false
                                )
                                newMilestoneText = ""
                                progress = DreamGoalsLogic.computeMilestoneProgressPercent(milestones, progress)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add milestone")
                    }
                }
                milestones.forEachIndexed { index, m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = m.completed,
                            onCheckedChange = { checked ->
                                milestones[index] = m.copy(completed = checked)
                                progress = DreamGoalsLogic.computeMilestoneProgressPercent(milestones, progress)
                            }
                        )
                        Text(
                            text = m.title,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (m.completed) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                milestones.removeAt(index)
                                if (milestones.isNotEmpty()) {
                                    progress = DreamGoalsLogic.computeMilestoneProgressPercent(milestones, progress)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove milestone", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                title,
                                description,
                                imageUri,
                                targetDateKey,
                                category,
                                status,
                                progress,
                                isPinned,
                                priority,
                                milestones.toList()
                            )
                        },
                        enabled = title.trim().isNotEmpty(),
                        shape = CircleShape,
                        modifier = Modifier.testTag("dream_goal_save_btn")
                    ) {
                        Text(if (existing == null) "Save Dream" else "Save Changes")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DreamGoalDetailDialog(
    goal: DreamGoalEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onChangeStatus: (DreamStatus) -> Unit,
    onChangePriority: (DreamPriority) -> Unit,
    onUpdateProgress: (Int) -> Unit,
    onAddMilestone: (String) -> Unit,
    onToggleMilestone: (String) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onAddUpdate: (String, String) -> Unit,
    onDeleteUpdate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val milestones = remember(goal.milestonesJson) { DreamGoalsLogic.decodeMilestones(goal.milestonesJson) }
    val updates = remember(goal.updatesJson) { DreamGoalsLogic.decodeUpdates(goal.updatesJson) }
    val priorityEnum = DreamPriority.fromLevel(goal.priority)
    val priorityColor = parseHexColor(priorityEnum.accentHex, MaterialTheme.colorScheme.primary)
    var sliderProgress by remember(goal.id, goal.progressPercent) { mutableIntStateOf(goal.progressPercent) }
    var newMilestone by remember { mutableStateOf("") }
    var newUpdateText by remember { mutableStateOf("") }
    var selectedUpdateKind by remember { mutableStateOf("UPDATE") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 780.dp),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row {
                        IconButton(onClick = onTogglePin, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (goal.isPinned) "Unpin dream" else "Pin dream",
                                tint = if (goal.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit dream goal")
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close details")
                        }
                    }
                }

                if (!goal.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = goal.imageUri,
                        contentDescription = "${goal.title} image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassPill(label = goal.category, selected = true, onClick = {})
                    LiquidGlassPill(
                        label = "Priority: ${priorityEnum.label}",
                        selected = true,
                        onClick = {
                            val nextIdx = (DreamPriority.entries.indexOf(priorityEnum) + 1) % DreamPriority.entries.size
                            onChangePriority(DreamPriority.entries[nextIdx])
                        },
                        accentColor = priorityColor
                    )
                    goal.targetDateKey?.let { dateKey ->
                        val rem = DreamGoalsLogic.daysRemaining(dateKey, todayDateKey())
                        val remLabel = when {
                            rem == null -> dateKey
                            rem > 0 -> "$dateKey • ${rem}d left"
                            rem == 0 -> "$dateKey • Today"
                            else -> "$dateKey • ${-rem}d overdue"
                        }
                        LiquidGlassPill(label = remLabel, selected = false, onClick = {})
                    }
                }

                if (goal.description.isNotBlank()) {
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text("Status", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DreamStatus.entries.forEach { st ->
                        LiquidGlassPill(
                            label = st.label,
                            selected = goal.status == st.key,
                            onClick = { onChangeStatus(st) }
                        )
                    }
                }

                // Editable Progress Bar & Slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Progress", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "$sliderProgress%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { sliderProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )
                    Slider(
                        value = sliderProgress.toFloat(),
                        onValueChange = { sliderProgress = it.roundToInt().coerceIn(0, 100) },
                        onValueChangeFinished = { onUpdateProgress(sliderProgress) },
                        valueRange = 0f..100f
                    )
                }

                HorizontalDivider()

                // Milestones Section
                Text(
                    text = "Milestones & Steps (${milestones.count { it.completed }}/${milestones.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newMilestone,
                        onValueChange = { newMilestone = it },
                        placeholder = { Text("Add new milestone step...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dream_detail_milestone_input")
                    )
                    Button(
                        onClick = {
                            if (newMilestone.trim().isNotEmpty()) {
                                onAddMilestone(newMilestone)
                                newMilestone = ""
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add step")
                    }
                }
                if (milestones.isEmpty()) {
                    Text(
                        text = "No milestones yet. Break this dream into smaller actionable steps above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    milestones.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .clickable { onToggleMilestone(m.id) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = m.completed,
                                onCheckedChange = { onToggleMilestone(m.id) }
                            )
                            Text(
                                text = m.title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (m.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (m.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteMilestone(m.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete milestone", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Notes, Updates & Achievements Section
                Text(
                    text = "Notes, Updates & Achievements (${updates.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPDATE" to "Update", "ACHIEVEMENT" to "Achievement", "NOTE" to "Note").forEach { (k, label) ->
                        LiquidGlassPill(
                            label = label,
                            selected = selectedUpdateKind == k,
                            onClick = { selectedUpdateKind = k }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newUpdateText,
                        onValueChange = { newUpdateText = it },
                        placeholder = {
                            Text(
                                when (selectedUpdateKind) {
                                    "ACHIEVEMENT" -> "Celebrate a win toward this dream..."
                                    "NOTE" -> "Jot down a thought or idea..."
                                    else -> "Log a progress update..."
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dream_detail_update_input")
                    )
                    Button(
                        onClick = {
                            if (newUpdateText.trim().isNotEmpty()) {
                                onAddUpdate(selectedUpdateKind, newUpdateText)
                                newUpdateText = ""
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Log")
                    }
                }

                if (updates.isEmpty()) {
                    Text(
                        text = "No updates or achievements logged yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    updates.forEach { u ->
                        val badgeIcon = when (u.kind) {
                            "ACHIEVEMENT" -> Icons.Rounded.EmojiEvents
                            "NOTE" -> Icons.Rounded.StickyNote2
                            else -> Icons.Rounded.Timeline
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(badgeIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${u.kind} • ${u.dateKey}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(text = u.text, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(
                                onClick = { onDeleteUpdate(u.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete update", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete Goal", color = MaterialTheme.colorScheme.error)
                    }
                    Button(onClick = onDismiss, shape = CircleShape) {
                        Text("Close")
                    }
                }
            }
        }
    }
}
