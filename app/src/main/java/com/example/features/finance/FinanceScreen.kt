package com.example.features.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.BudgetGoalEntity
import com.example.core.data.local.db.FinanceTransactionEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutEngine
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalEditableCardHost
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.diary.todayDateKey
import java.text.NumberFormat
import java.util.Locale

private val FINANCE_CATEGORIES = listOf("Work", "Salary", "Food", "Transport", "Bills", "Shopping", "Health", "Investment", "General")
private val PAYMENT_METHODS = listOf("UPI", "Bank", "Card", "Cash")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceScreen(
    viewModel: FinanceViewModel,
    quickTriggerAction: String? = null,
    onConsumeQuickAction: () -> Unit = {},
    headerContent: (@Composable () -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var editingTx by remember { mutableStateOf<FinanceTransactionEntity?>(null) }
    var newTxType by remember { mutableStateOf<String?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    if (quickTriggerAction != null) {
        androidx.compose.runtime.LaunchedEffect(quickTriggerAction) {
            when (quickTriggerAction) {
                "ADD_INCOME" -> newTxType = "INCOME"
                "ADD_EXPENSE" -> newTxType = "EXPENSE"
                "SYNC_WORK" -> viewModel.syncWorkEarningsNow()
            }
            onConsumeQuickAction()
        }
    }

    val defaultCards = remember {
        listOf(
            UniversalCardLayoutItem("fin_overview", "Balance & Cashflow Overview", widthSpan = 2),
            UniversalCardLayoutItem("fin_charts", "Income, Expense & Savings Charts", widthSpan = 2),
            UniversalCardLayoutItem("fin_budgets", "Monthly Budgets & Savings Goals", widthSpan = 2),
            UniversalCardLayoutItem("fin_transactions", "Transactions & Filters", widthSpan = 2)
        )
    }
    val sectionController = rememberUniversalSectionController(
        userId = uiState.userId,
        sectionId = "finance",
        sectionLabel = "Finance",
        defaultCards = defaultCards
    )

    val filteredTransactions = remember(
        uiState.transactions,
        uiState.searchQuery,
        uiState.typeFilter,
        uiState.categoryFilter,
        uiState.monthFilter
    ) {
        uiState.transactions.filter { tx ->
            val typeOk = uiState.typeFilter == "ALL" || tx.type == uiState.typeFilter
            val catOk = uiState.categoryFilter == "ALL" || tx.category.equals(uiState.categoryFilter, ignoreCase = true)
            val monthOk = uiState.monthFilter == "ALL" || tx.dateKey.startsWith(uiState.monthFilter)
            val q = uiState.searchQuery.trim()
            val qOk = q.isEmpty() ||
                tx.title.contains(q, ignoreCase = true) ||
                tx.category.contains(q, ignoreCase = true) ||
                (tx.notes ?: "").contains(q, ignoreCase = true) ||
                tx.paymentMethod.contains(q, ignoreCase = true)
            typeOk && catOk && monthOk && qOk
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
            if (headerContent != null) {
                item { headerContent() }
            }

            item {
                SectionCustomizeToolbar(
                    sectionId = "finance",
                    isEditMode = sectionController.isEditMode,
                    hiddenCount = sectionController.cardItems.count { !it.visible || it.removed },
                    onToggleEditMode = { sectionController.onSetEditMode(!sectionController.isEditMode) },
                    onAddWidgetOrShortcut = sectionController.onOpenPicker,
                    onShowHiddenSheet = sectionController.onOpenHiddenDialog,
                    onResetLayout = sectionController.onResetCardLayout,
                    onCancelEditMode = sectionController.onCancelEditMode
                )
            }

            if (!uiState.statusMessage.isNullOrBlank()) {
                item {
                    LiquidGlassCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiState.statusMessage ?: "",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearStatusMessage() }) {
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
                                    "fin_overview" -> {
                                        FinanceOverviewCard(
                                            title = title,
                                            summary = uiState.summary,
                                            onAddIncome = { newTxType = "INCOME" },
                                            onAddExpense = { newTxType = "EXPENSE" },
                                            onAddSaving = { newTxType = "SAVING" },
                                            onSyncWork = { viewModel.syncWorkEarningsNow() },
                                            modifier = minHeightMod
                                        )
                                    }

                                    "fin_charts" -> {
                                        FinanceChartsCard(
                                            title = title,
                                            summary = uiState.summary,
                                            modifier = minHeightMod
                                        )
                                    }

                                    "fin_budgets" -> {
                                        FinanceBudgetsCard(
                                            title = title,
                                            goals = uiState.budgetGoals,
                                            transactions = uiState.transactions,
                                            onAddBudgetOrGoal = { showBudgetDialog = true },
                                            onDeleteGoal = { viewModel.deleteBudgetGoal(it.id) },
                                            modifier = minHeightMod
                                        )
                                    }

                                    "fin_transactions" -> {
                                        FinanceTransactionsCard(
                                            title = title,
                                            uiState = uiState,
                                            filtered = filteredTransactions,
                                            onSearchChange = { viewModel.setSearchQuery(it) },
                                            onTypeFilter = { viewModel.setTypeFilter(it) },
                                            onCategoryFilter = { viewModel.setCategoryFilter(it) },
                                            onMonthFilter = { viewModel.setMonthFilter(it) },
                                            onEditTx = { editingTx = it },
                                            onDeleteTx = { viewModel.deleteTransaction(it) },
                                            modifier = minHeightMod
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Empty customizable Finance space for Paytm / UPI / banking live Android widgets or shortcuts
            item {
                UniversalSectionWidgetsBlock(
                    controller = sectionController,
                    showEmptyDropSlot = false,
                    emptyTitle = "Space for Finance Widgets (e.g. Paytm / UPI)",
                    emptySubtitle = "Tap to place any installed payment widget like Paytm, GPay widget, or Finance app shortcut directly inside Finance"
                )
            }
        }
    }

    val txModalType = newTxType
    if (txModalType != null || editingTx != null) {
        TransactionEditorDialog(
            initialType = txModalType ?: editingTx?.type ?: "EXPENSE",
            existing = editingTx,
            onSave = { type, amount, cat, title, dateKey, method, notes ->
                viewModel.upsertTransaction(editingTx, type, amount, cat, title, dateKey, method, notes)
                newTxType = null
                editingTx = null
            },
            onDismiss = {
                newTxType = null
                editingTx = null
            }
        )
    }

    if (showBudgetDialog) {
        BudgetGoalEditorDialog(
            onSave = { title, cat, target, current, kind, monthKey ->
                viewModel.upsertBudgetGoal(null, title, cat, target, current, kind, monthKey)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinanceOverviewCard(
    title: String,
    summary: FinanceSummaryStats,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onAddSaving: () -> Unit,
    onSyncWork: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(contentPadding = 12.dp, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSyncWork,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("finance_work_sync_btn")
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Work Sync", style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Available Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = formatCurrency(summary.availableBalance),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.availableBalance >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = "Today +${formatCurrency(summary.todayIncome)} / -${formatCurrency(summary.todayExpense)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatTile("Income", formatCurrency(summary.totalIncome), Color(0xFF34D399), Modifier.weight(1f))
                StatTile("Expenses", formatCurrency(summary.totalExpense), Color(0xFFFB7185), Modifier.weight(1f))
                StatTile("Savings", formatCurrency(summary.totalSavings), Color(0xFF22D3EE), Modifier.weight(1f))
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onAddIncome,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("finance_add_income_btn")
                ) {
                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Income", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onAddExpense,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("finance_add_expense_btn")
                ) {
                    Icon(Icons.Rounded.TrendingDown, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Expense", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onAddSaving,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("finance_add_saving_btn")
                ) {
                    Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Saving", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FinanceChartsCard(
    title: String,
    summary: FinanceSummaryStats,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            val maxMonthly = maxOf(summary.monthIncome, summary.monthExpense, summary.monthSavings, 1.0)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(14.dp)
            ) {
                val values = listOf(
                    summary.monthIncome to Color(0xFF34D399),
                    summary.monthExpense to Color(0xFFFB7185),
                    summary.monthSavings to Color(0xFF22D3EE)
                )
                val barW = (size.width / 5f).coerceAtMost(56f)
                val gap = (size.width - barW * 3f) / 4f
                values.forEachIndexed { idx, (amt, col) ->
                    val ratio = (amt / maxMonthly).toFloat().coerceIn(0.06f, 1f)
                    val h = size.height * ratio
                    val x = gap + idx * (barW + gap)
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("Month Income", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                Text("Month Expense", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFB7185))
                Text("Month Savings", style = MaterialTheme.typography.labelSmall, color = Color(0xFF22D3EE))
            }

            if (summary.categoryExpenseTotals.isNotEmpty()) {
                Text("Top Monthly Expense Categories", style = MaterialTheme.typography.labelLarge)
                val topMax = summary.categoryExpenseTotals.first().second.coerceAtLeast(1.0)
                summary.categoryExpenseTotals.take(4).forEach { (cat, amt) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cat, style = MaterialTheme.typography.bodySmall)
                            Text(formatCurrency(amt), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        LinearProgressIndicator(
                            progress = { (amt / topMax).toFloat().coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceBudgetsCard(
    title: String,
    goals: List<BudgetGoalEntity>,
    transactions: List<FinanceTransactionEntity>,
    onAddBudgetOrGoal: () -> Unit,
    onDeleteGoal: (BudgetGoalEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Button(onClick = onAddBudgetOrGoal, shape = CircleShape, modifier = Modifier.testTag("add_budget_goal_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Budget / Goal")
                }
            }
            if (goals.isEmpty()) {
                Text(
                    text = "Set monthly category budgets or savings goals to track real progress automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                goals.forEach { goal ->
                    val actualSpentOrSaved = if (goal.kind == "BUDGET") {
                        transactions
                            .filter { it.type == "EXPENSE" && it.dateKey.startsWith(goal.monthKey) && (goal.category == "All" || it.category.equals(goal.category, ignoreCase = true)) }
                            .sumOf { it.amount }
                    } else {
                        goal.currentAmount
                    }
                    val progress = (actualSpentOrSaved / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${goal.title} (${goal.kind.replace('_', ' ')})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${formatCurrency(actualSpentOrSaved)} / ${formatCurrency(goal.targetAmount)} • ${goal.monthKey}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteGoal(goal) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget goal", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = if (goal.kind == "BUDGET" && progress > 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceTransactionsCard(
    title: String,
    uiState: FinanceUiState,
    filtered: List<FinanceTransactionEntity>,
    onSearchChange: (String) -> Unit,
    onTypeFilter: (String) -> Unit,
    onCategoryFilter: (String) -> Unit,
    onMonthFilter: (String) -> Unit,
    onEditTx: (FinanceTransactionEntity) -> Unit,
    onDeleteTx: (FinanceTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("$title (${filtered.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search title, category, notes, payment...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("finance_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "INCOME", "EXPENSE", "SAVING")) { t ->
                    LiquidGlassPill(label = t, selected = uiState.typeFilter == t, onClick = { onTypeFilter(t) })
                }
                item {
                    val thisMonth = todayDateKey().take(7)
                    LiquidGlassPill(
                        label = if (uiState.monthFilter == "ALL") "All Dates" else thisMonth,
                        selected = uiState.monthFilter != "ALL",
                        onClick = {
                            onMonthFilter(if (uiState.monthFilter == "ALL") thisMonth else "ALL")
                        }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    LiquidGlassPill(label = "All Categories", selected = uiState.categoryFilter == "ALL", onClick = { onCategoryFilter("ALL") })
                }
                items(FINANCE_CATEGORIES) { c ->
                    LiquidGlassPill(label = c, selected = uiState.categoryFilter == c, onClick = { onCategoryFilter(c) })
                }
            }

            if (filtered.isEmpty()) {
                Text(
                    text = "No transactions recorded for this filter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                var expandedTxId by remember { mutableStateOf<String?>(null) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { tx ->
                        val expanded = expandedTxId == tx.id
                        val amtColor = when (tx.type) {
                            "INCOME" -> Color(0xFF34D399)
                            "EXPENSE" -> Color(0xFFFB7185)
                            else -> Color(0xFF22D3EE)
                        }
                        val sign = if (tx.type == "EXPENSE") "-" else "+"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                .clickable { expandedTxId = if (expanded) null else tx.id }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("finance_tx_row_${tx.id}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${tx.dateKey} • ${tx.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$sign${formatCurrency(tx.amount)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = amtColor
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (expanded) "Collapse details" else "Expand details",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val syncTag = if (tx.linkedCheckinId != null) " • Synced from Work" else ""
                                    Text(
                                        text = "Paid via ${tx.paymentMethod}$syncTag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (!tx.notes.isNullOrBlank()) {
                                        Text(
                                            text = tx.notes ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { onEditTx(tx) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("finance_tx_edit_${tx.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit")
                                        }
                                        TextButton(
                                            onClick = { onDeleteTx(tx) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("finance_tx_delete_${tx.id}")
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Delete", color = MaterialTheme.colorScheme.error)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionEditorDialog(
    initialType: String,
    existing: FinanceTransactionEntity?,
    onSave: (type: String, amount: Double, cat: String, title: String, dateKey: String, method: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember(existing, initialType) { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember(existing) { mutableStateOf(existing?.amount?.toString() ?: "") }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: FINANCE_CATEGORIES.first()) }
    var dateKey by remember(existing) { mutableStateOf(existing?.dateKey ?: todayDateKey()) }
    var method by remember(existing) { mutableStateOf(existing?.paymentMethod ?: "UPI") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New $type" else "Edit Transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INCOME", "EXPENSE", "SAVING").forEach { t ->
                        LiquidGlassPill(label = t, selected = type == t, onClick = { type = t })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Description / Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FINANCE_CATEGORIES) { c ->
                        LiquidGlassPill(label = c, selected = category == c, onClick = { category = c })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PAYMENT_METHODS) { m ->
                        LiquidGlassPill(label = m, selected = method == m, onClick = { method = m })
                    }
                }
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it },
                    label = { Text("Date (yyyy-MM-dd)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsedAmt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onSave(type, parsedAmt, category, title, dateKey, method, notes) },
                enabled = parsedAmt > 0.0,
                modifier = Modifier.testTag("tx_save_btn")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetGoalEditorDialog(
    onSave: (title: String, cat: String, target: Double, current: Double, kind: String, monthKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var kind by remember { mutableStateOf("BUDGET") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food") }
    var targetText by remember { mutableStateOf("") }
    var currentText by remember { mutableStateOf("0") }
    var monthKey by remember { mutableStateOf(todayDateKey().take(7)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Budget or Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPill(label = "Monthly Budget", selected = kind == "BUDGET", onClick = { kind = "BUDGET" })
                    LiquidGlassPill(label = "Savings Goal", selected = kind == "SAVINGS_GOAL", onClick = { kind = "SAVINGS_GOAL" })
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (or All)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Target Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (kind == "SAVINGS_GOAL") {
                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { currentText = it },
                        label = { Text("Current Saved Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(value = monthKey, onValueChange = { monthKey = it }, label = { Text("Month (yyyy-MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val target = targetText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onSave(title, category, target, currentText.toDoubleOrNull() ?: 0.0, kind, monthKey) },
                enabled = title.isNotBlank() && target > 0.0
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatCurrency(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }
    val prefix = if (amount < 0) "-₹" else "₹"
    return "$prefix${nf.format(kotlin.math.abs(amount))}"
}
