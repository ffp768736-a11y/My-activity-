package com.example.features.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.data.local.db.DreamGoalEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor

@Composable
fun DreamGoalsSection(
    uiState: DiaryUiState,
    viewModel: DiaryViewModel,
    headerContent: @Composable () -> Unit
) {
    val filterState = uiState.dreamGoalsFilter
    var showEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<DreamGoalEntity?>(null) }
    var detailGoalId by remember { mutableStateOf<String?>(null) }

    val filteredSorted = remember(uiState.dreamGoals, filterState.searchQuery, filterState.categoryFilter) {
        DreamGoalsLogic.filterAndSort(
            goals = uiState.dreamGoals,
            query = filterState.searchQuery,
            categoryFilter = filterState.categoryFilter
        )
    }
    val (activeGoals, completedGoals, postponedGoals) = remember(filteredSorted) {
        DreamGoalsLogic.splitByStatus(filteredSorted)
    }

    val activeTotal = remember(uiState.dreamGoals) { uiState.dreamGoals.count { it.status == DreamStatus.ACTIVE.key } }
    val completedTotal = remember(uiState.dreamGoals) { uiState.dreamGoals.count { it.status == DreamStatus.COMPLETED.key } }
    val postponedTotal = remember(uiState.dreamGoals) { uiState.dreamGoals.count { it.status == DreamStatus.POSTPONED.key } }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { headerContent() }

            // Overview + Search + Create CTA
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "Dream Goals",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Long-term dreams, milestones, updates & achievements",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    editingGoal = null
                                    showEditor = true
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dream_goals_add_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Dream")
                            }
                        }

                        // Search
                        OutlinedTextField(
                            value = filterState.searchQuery,
                            onValueChange = viewModel::setDreamSearchQuery,
                            placeholder = { Text("Search dreams, categories, dates...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dream_goals_search_input")
                        )

                        // Status filter pills (with live totals)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                LiquidGlassPill(
                                    label = "All (${uiState.dreamGoals.size})",
                                    selected = filterState.statusFilter == "ALL",
                                    onClick = { viewModel.setDreamStatusFilter("ALL") }
                                )
                            }
                            item {
                                LiquidGlassPill(
                                    label = "Active ($activeTotal)",
                                    selected = filterState.statusFilter == DreamStatus.ACTIVE.key,
                                    onClick = { viewModel.setDreamStatusFilter(DreamStatus.ACTIVE.key) }
                                )
                            }
                            item {
                                LiquidGlassPill(
                                    label = "Completed ($completedTotal)",
                                    selected = filterState.statusFilter == DreamStatus.COMPLETED.key,
                                    onClick = { viewModel.setDreamStatusFilter(DreamStatus.COMPLETED.key) }
                                )
                            }
                            item {
                                LiquidGlassPill(
                                    label = "Postponed ($postponedTotal)",
                                    selected = filterState.statusFilter == DreamStatus.POSTPONED.key,
                                    onClick = { viewModel.setDreamStatusFilter(DreamStatus.POSTPONED.key) }
                                )
                            }
                        }

                        // Category filter pills
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                LiquidGlassPill(
                                    label = "All Categories",
                                    selected = filterState.categoryFilter == "ALL",
                                    onClick = { viewModel.setDreamCategoryFilter("ALL") }
                                )
                            }
                            items(DREAM_GOAL_CATEGORIES) { cat ->
                                LiquidGlassPill(
                                    label = cat,
                                    selected = filterState.categoryFilter == cat,
                                    onClick = { viewModel.setDreamCategoryFilter(cat) }
                                )
                            }
                        }
                    }
                }
            }

            if (filteredSorted.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (uiState.dreamGoals.isEmpty()) "No Dream Goals Yet" else "No Dream Goals Match Your Filter",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Capture your biggest long-term visions with cover art, target dates, milestones, and achievement logs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    editingGoal = null
                                    showEditor = true
                                },
                                shape = CircleShape
                            ) {
                                Text("Add Your First Dream")
                            }
                        }
                    }
                }
            } else {
                // Separate Section 1: ACTIVE GOALS
                if (filterState.statusFilter == "ALL" || filterState.statusFilter == DreamStatus.ACTIVE.key) {
                    item {
                        DreamStatusSectionHeader(
                            title = "Active Dreams",
                            count = activeGoals.size,
                            icon = Icons.Rounded.Flag
                        )
                    }
                    if (activeGoals.isEmpty()) {
                        item { DreamEmptyStatusHint("No active dreams right now.") }
                    } else {
                        items(activeGoals, key = { "active_${it.id}" }) { goal ->
                            DreamGoalCard(
                                goal = goal,
                                onOpenDetail = { detailGoalId = goal.id },
                                onEdit = {
                                    editingGoal = goal
                                    showEditor = true
                                },
                                onTogglePin = { viewModel.togglePinDreamGoal(goal) },
                                onToggleMilestone = { mId -> viewModel.toggleDreamMilestone(goal, mId) },
                                onCycleStatus = { nextStatus -> viewModel.setDreamGoalStatus(goal, nextStatus) },
                                onDelete = { viewModel.deleteDreamGoal(goal) }
                            )
                        }
                    }
                }

                // Separate Section 2: COMPLETED GOALS
                if (filterState.statusFilter == "ALL" || filterState.statusFilter == DreamStatus.COMPLETED.key) {
                    item {
                        DreamStatusSectionHeader(
                            title = "Completed Dreams",
                            count = completedGoals.size,
                            icon = Icons.Rounded.CheckCircle
                        )
                    }
                    if (completedGoals.isEmpty()) {
                        item { DreamEmptyStatusHint("No completed dreams yet — keep building!") }
                    } else {
                        items(completedGoals, key = { "completed_${it.id}" }) { goal ->
                            DreamGoalCard(
                                goal = goal,
                                onOpenDetail = { detailGoalId = goal.id },
                                onEdit = {
                                    editingGoal = goal
                                    showEditor = true
                                },
                                onTogglePin = { viewModel.togglePinDreamGoal(goal) },
                                onToggleMilestone = { mId -> viewModel.toggleDreamMilestone(goal, mId) },
                                onCycleStatus = { nextStatus -> viewModel.setDreamGoalStatus(goal, nextStatus) },
                                onDelete = { viewModel.deleteDreamGoal(goal) }
                            )
                        }
                    }
                }

                // Separate Section 3: POSTPONED GOALS
                if (filterState.statusFilter == "ALL" || filterState.statusFilter == DreamStatus.POSTPONED.key) {
                    item {
                        DreamStatusSectionHeader(
                            title = "Postponed Dreams",
                            count = postponedGoals.size,
                            icon = Icons.Rounded.PauseCircle
                        )
                    }
                    if (postponedGoals.isEmpty()) {
                        item { DreamEmptyStatusHint("No postponed dreams.") }
                    } else {
                        items(postponedGoals, key = { "postponed_${it.id}" }) { goal ->
                            DreamGoalCard(
                                goal = goal,
                                onOpenDetail = { detailGoalId = goal.id },
                                onEdit = {
                                    editingGoal = goal
                                    showEditor = true
                                },
                                onTogglePin = { viewModel.togglePinDreamGoal(goal) },
                                onToggleMilestone = { mId -> viewModel.toggleDreamMilestone(goal, mId) },
                                onCycleStatus = { nextStatus -> viewModel.setDreamGoalStatus(goal, nextStatus) },
                                onDelete = { viewModel.deleteDreamGoal(goal) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        DreamGoalEditorDialog(
            existing = editingGoal,
            onSave = { title, desc, imgUri, dateKey, cat, status, prog, pinned, prio, milestones ->
                viewModel.saveDreamGoal(
                    existing = editingGoal,
                    title = title,
                    description = desc,
                    pickedImageUri = imgUri,
                    targetDateKey = dateKey,
                    category = cat,
                    status = status,
                    progressPercent = prog,
                    isPinned = pinned,
                    priority = prio,
                    milestones = milestones
                )
                showEditor = false
                editingGoal = null
            },
            onDismiss = {
                showEditor = false
                editingGoal = null
            }
        )
    }

    val activeDetail = detailGoalId?.let { targetId ->
        uiState.dreamGoals.firstOrNull { it.id == targetId }
    }
    if (activeDetail != null) {
        DreamGoalDetailDialog(
            goal = activeDetail,
            onEdit = {
                detailGoalId = null
                editingGoal = activeDetail
                showEditor = true
            },
            onDelete = {
                detailGoalId = null
                viewModel.deleteDreamGoal(activeDetail)
            },
            onTogglePin = { viewModel.togglePinDreamGoal(activeDetail) },
            onChangeStatus = { viewModel.setDreamGoalStatus(activeDetail, it) },
            onChangePriority = { viewModel.setDreamGoalPriority(activeDetail, it) },
            onUpdateProgress = { viewModel.updateDreamGoalProgress(activeDetail, it) },
            onAddMilestone = { viewModel.addDreamMilestone(activeDetail, it) },
            onToggleMilestone = { viewModel.toggleDreamMilestone(activeDetail, it) },
            onDeleteMilestone = { viewModel.deleteDreamMilestone(activeDetail, it) },
            onAddUpdate = { kind, text -> viewModel.addDreamUpdate(activeDetail, kind, text) },
            onDeleteUpdate = { viewModel.deleteDreamUpdate(activeDetail, it) },
            onDismiss = { detailGoalId = null }
        )
    }
}

@Composable
private fun DreamStatusSectionHeader(
    title: String,
    count: Int,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DreamEmptyStatusHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

@Composable
private fun DreamGoalCard(
    goal: DreamGoalEntity,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMilestone: (String) -> Unit,
    onCycleStatus: (DreamStatus) -> Unit,
    onDelete: () -> Unit
) {
    val milestones = remember(goal.milestonesJson) { DreamGoalsLogic.decodeMilestones(goal.milestonesJson) }
    val updates = remember(goal.updatesJson) { DreamGoalsLogic.decodeUpdates(goal.updatesJson) }
    val priorityEnum = DreamPriority.fromLevel(goal.priority)
    val priorityColor = parseHexColor(priorityEnum.accentHex, MaterialTheme.colorScheme.primary)
    val currentStatus = DreamStatus.fromKey(goal.status)

    LiquidGlassCard(
        modifier = Modifier
            .clickable { onOpenDetail() }
            .testTag("dream_goal_card_${goal.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!goal.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = goal.imageUri,
                    contentDescription = "${goal.title} cover image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(priorityColor.copy(alpha = 0.18f))
                                .border(1.dp, priorityColor.copy(alpha = 0.55f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${goal.category} • ${priorityEnum.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = priorityColor
                            )
                        }
                        if (goal.isPinned) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (goal.description.isNotBlank()) {
                        Text(
                            text = goal.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row {
                    IconButton(onClick = onTogglePin, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = if (goal.isPinned) "Unpin" else "Pin",
                            tint = if (goal.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit goal")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Progress bar & target countdown
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val targetLabel = goal.targetDateKey?.let { key ->
                        val rem = DreamGoalsLogic.daysRemaining(key, todayDateKey())
                        if (rem != null && rem >= 0) "Target $key (${rem}d left)" else "Target $key"
                    } ?: "Ongoing Vision"
                    Text(targetLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${goal.progressPercent}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { goal.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
            }

            // Preview up to 2 interactive milestones directly on card
            if (milestones.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    milestones.take(2).forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleMilestone(m.id) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = m.completed,
                                onCheckedChange = { onToggleMilestone(m.id) }
                            )
                            Text(
                                text = m.title,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (m.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (m.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (milestones.size > 2) {
                        Text(
                            text = "+${milestones.size - 2} more milestones • tap to view all",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Bottom footer: Updates count & Status switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${updates.size} notes & updates",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (currentStatus) {
                        DreamStatus.ACTIVE -> {
                            OutlinedButton(
                                onClick = { onCycleStatus(DreamStatus.POSTPONED) },
                                shape = CircleShape
                            ) {
                                Text("Postpone")
                            }
                            Button(
                                onClick = { onCycleStatus(DreamStatus.COMPLETED) },
                                shape = CircleShape
                            ) {
                                Text("Complete")
                            }
                        }
                        DreamStatus.COMPLETED -> {
                            OutlinedButton(
                                onClick = { onCycleStatus(DreamStatus.ACTIVE) },
                                shape = CircleShape
                            ) {
                                Text("Reopen")
                            }
                        }
                        DreamStatus.POSTPONED -> {
                            Button(
                                onClick = { onCycleStatus(DreamStatus.ACTIVE) },
                                shape = CircleShape
                            ) {
                                Text("Resume")
                            }
                        }
                    }
                }
            }
        }
    }
}
