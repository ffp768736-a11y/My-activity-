package com.example.features.finance

import com.example.core.data.local.db.ActivityCheckInEntity
import com.example.core.data.local.db.FinanceTransactionEntity
import com.example.core.data.local.db.PersonalOsDatabase
import kotlinx.coroutines.flow.first
import java.util.UUID

object WorkEarningsSyncManager {

    /**
     * Pure deterministic builder/updater used for both Work check-in sync and unit tests.
     * Ensures linkedCheckinId is always preserved so duplicate transactions are never created.
     */
    fun buildSyncedTransaction(
        existingLinked: FinanceTransactionEntity?,
        userId: String,
        checkIn: ActivityCheckInEntity,
        activityName: String
    ): FinanceTransactionEntity? {
        val amount = checkIn.earnings ?: return null
        if (amount <= 0.0) return null

        val title = buildString {
            append(activityName.ifBlank { "Work" })
            append(" Earnings")
            if ((checkIn.hours ?: 0.0) > 0.0) {
                append(" (${String.format("%.1f", checkIn.hours)}h)")
            }
        }

        return FinanceTransactionEntity(
            id = existingLinked?.id ?: "${userId}_work_${checkIn.id}_${UUID.randomUUID().toString().take(6)}",
            userId = userId,
            type = "INCOME",
            amount = amount,
            category = "Work",
            title = title,
            dateKey = checkIn.dateKey,
            linkedCheckinId = checkIn.id,
            notes = checkIn.notes ?: "Synced automatically from Activity Work log",
            paymentMethod = existingLinked?.paymentMethod ?: "Bank",
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun syncSingleCheckIn(
        database: PersonalOsDatabase,
        userId: String,
        checkIn: ActivityCheckInEntity,
        activityName: String,
        isWorkCategory: Boolean
    ) {
        val financeDao = database.financeTransactionDao()
        val existing = financeDao.findByLinkedCheckin(userId, checkIn.id)
        if (!isWorkCategory || (checkIn.earnings ?: 0.0) <= 0.0) {
            if (existing != null) {
                financeDao.deleteByLinkedCheckin(userId, checkIn.id)
            }
            return
        }
        val tx = buildSyncedTransaction(existing, userId, checkIn, activityName)
        if (tx != null) {
            financeDao.upsert(tx)
        }
    }

    suspend fun syncAllWorkEarnings(database: PersonalOsDatabase, userId: String): Int {
        val categories = database.activityCategoryDao().observeCategories(userId).first()
        val workCategories = categories.filter { it.categoryType == "WORK" }.associateBy { it.id }
        if (workCategories.isEmpty()) return 0

        val checkIns = database.activityCheckInDao().getAllSnapshot(userId)
        val financeDao = database.financeTransactionDao()
        var syncedCount = 0
        checkIns.forEach { checkIn ->
            val workCat = workCategories[checkIn.activityId]
            if (workCat != null && (checkIn.earnings ?: 0.0) > 0.0) {
                val existing = financeDao.findByLinkedCheckin(userId, checkIn.id)
                val tx = buildSyncedTransaction(existing, userId, checkIn, workCat.name)
                if (tx != null) {
                    financeDao.upsert(tx)
                    syncedCount++
                }
            }
        }
        return syncedCount
    }
}
