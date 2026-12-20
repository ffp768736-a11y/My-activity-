package com.example.features.finance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.db.BudgetGoalEntity
import com.example.core.data.local.db.FinanceTransactionEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.features.diary.todayDateKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class FinanceSummaryStats(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val totalSavings: Double = 0.0,
    val availableBalance: Double = 0.0,
    val todayIncome: Double = 0.0,
    val todayExpense: Double = 0.0,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val monthSavings: Double = 0.0,
    val categoryExpenseTotals: List<Pair<String, Double>> = emptyList()
)

fun computeFinanceSummary(
    transactions: List<FinanceTransactionEntity>,
    todayKey: String,
    monthKey: String
): FinanceSummaryStats {
    val income = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val expense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val savings = transactions.filter { it.type == "SAVING" }.sumOf { it.amount }

    val todayTx = transactions.filter { it.dateKey == todayKey }
    val monthTx = transactions.filter { it.dateKey.startsWith(monthKey) }

    val catExpenses = monthTx
        .filter { it.type == "EXPENSE" }
        .groupBy { it.category }
        .map { (cat, list) -> cat to list.sumOf { it.amount } }
        .sortedByDescending { it.second }

    return FinanceSummaryStats(
        totalIncome = income,
        totalExpense = expense,
        totalSavings = savings,
        availableBalance = income - expense,
        todayIncome = todayTx.filter { it.type == "INCOME" }.sumOf { it.amount },
        todayExpense = todayTx.filter { it.type == "EXPENSE" }.sumOf { it.amount },
        monthIncome = monthTx.filter { it.type == "INCOME" }.sumOf { it.amount },
        monthExpense = monthTx.filter { it.type == "EXPENSE" }.sumOf { it.amount },
        monthSavings = monthTx.filter { it.type == "SAVING" }.sumOf { it.amount },
        categoryExpenseTotals = catExpenses
    )
}

data class FinanceUiState(
    val userId: String = "local_default",
    val transactions: List<FinanceTransactionEntity> = emptyList(),
    val budgetGoals: List<BudgetGoalEntity> = emptyList(),
    val summary: FinanceSummaryStats = FinanceSummaryStats(),
    val searchQuery: String = "",
    val typeFilter: String = "ALL", // ALL, INCOME, EXPENSE, SAVING
    val categoryFilter: String = "ALL",
    val monthFilter: String = todayDateKey().take(7), // yyyy-MM or ALL
    val statusMessage: String? = null
)

class FinanceViewModel(
    application: Application,
    private val userId: String
) : AndroidViewModel(application) {

    private val database = PersonalOsDatabase.getInstance(application)

    private val _searchQuery = MutableStateFlow("")
    private val _typeFilter = MutableStateFlow("ALL")
    private val _categoryFilter = MutableStateFlow("ALL")
    private val _monthFilter = MutableStateFlow(todayDateKey().take(7))
    private val _statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FinanceUiState> = combine(
        database.financeTransactionDao().observeAll(userId),
        database.budgetGoalDao().observeAll(userId),
        _searchQuery,
        _typeFilter,
        _categoryFilter,
        _monthFilter,
        _statusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val transactions = values[0] as List<FinanceTransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val budgets = values[1] as List<BudgetGoalEntity>
        val query = values[2] as String
        val typeFilter = values[3] as String
        val catFilter = values[4] as String
        val monthFilter = values[5] as String
        val msg = values[6] as String?

        val today = todayDateKey()
        val effectiveMonth = if (monthFilter == "ALL") today.take(7) else monthFilter
        val summary = computeFinanceSummary(transactions, today, effectiveMonth)

        FinanceUiState(
            userId = userId,
            transactions = transactions,
            budgetGoals = budgets,
            summary = summary,
            searchQuery = query,
            typeFilter = typeFilter,
            categoryFilter = catFilter,
            monthFilter = monthFilter,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FinanceUiState(userId = userId)
    )

    init {
        viewModelScope.launch {
            database.ensureSeededForUser(userId)
            WorkEarningsSyncManager.syncAllWorkEarnings(database, userId)
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setTypeFilter(type: String) {
        _typeFilter.value = type
    }

    fun setCategoryFilter(category: String) {
        _categoryFilter.value = category
    }

    fun setMonthFilter(monthKey: String) {
        _monthFilter.value = monthKey
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun upsertTransaction(
        existing: FinanceTransactionEntity?,
        type: String,
        amount: Double,
        category: String,
        title: String,
        dateKey: String,
        paymentMethod: String,
        notes: String
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            val entity = FinanceTransactionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                userId = userId,
                type = type,
                amount = amount,
                category = category.ifBlank { "General" },
                title = title.ifBlank { "$type • $category" },
                dateKey = dateKey.ifBlank { todayDateKey() },
                linkedCheckinId = existing?.linkedCheckinId,
                notes = notes.trim().takeIf { it.isNotBlank() },
                paymentMethod = paymentMethod.ifBlank { "UPI" },
                updatedAtMillis = System.currentTimeMillis()
            )
            database.financeTransactionDao().upsert(entity)
            _statusMessage.value = "${type.lowercase().replaceFirstChar { it.uppercase() }} saved"
        }
    }

    fun deleteTransaction(tx: FinanceTransactionEntity) {
        viewModelScope.launch {
            database.financeTransactionDao().deleteById(userId, tx.id)
            _statusMessage.value = "Transaction deleted"
        }
    }

    fun syncWorkEarningsNow() {
        viewModelScope.launch {
            val synced = WorkEarningsSyncManager.syncAllWorkEarnings(database, userId)
            _statusMessage.value = if (synced > 0) {
                "Verified $synced Work earning logs (no duplicates)"
            } else {
                "No Work check-ins with earnings yet. Log Work earnings in Activity."
            }
        }
    }

    fun upsertBudgetGoal(
        existing: BudgetGoalEntity?,
        title: String,
        category: String,
        targetAmount: Double,
        currentAmount: Double,
        kind: String,
        monthKey: String
    ) {
        if (title.isBlank() || targetAmount <= 0.0) return
        viewModelScope.launch {
            database.budgetGoalDao().upsert(
                BudgetGoalEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    userId = userId,
                    title = title.trim(),
                    category = category.trim().ifBlank { "General" },
                    targetAmount = targetAmount,
                    currentAmount = currentAmount.coerceAtLeast(0.0),
                    monthKey = monthKey.ifBlank { todayDateKey().take(7) },
                    kind = kind,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteBudgetGoal(id: String) {
        viewModelScope.launch {
            database.budgetGoalDao().deleteById(userId, id)
        }
    }
}
