package com.example.core.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityCategoryDao {
    @Query("SELECT * FROM activity_categories WHERE userId = :userId AND archived = 0 ORDER BY sortOrder ASC")
    fun observeCategories(userId: String): Flow<List<ActivityCategoryEntity>>

    @Query("SELECT COUNT(*) FROM activity_categories WHERE userId = :userId")
    suspend fun countForUser(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<ActivityCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: ActivityCategoryEntity)

    @Query("DELETE FROM activity_categories WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface ActivityCheckInDao {
    @Query("SELECT * FROM activity_checkins WHERE userId = :userId AND dateKey = :dateKey")
    fun observeForDate(userId: String, dateKey: String): Flow<List<ActivityCheckInEntity>>

    @Query("SELECT * FROM activity_checkins WHERE userId = :userId ORDER BY dateKey DESC")
    fun observeAll(userId: String): Flow<List<ActivityCheckInEntity>>

    @Query("SELECT * FROM activity_checkins WHERE userId = :userId ORDER BY dateKey DESC")
    suspend fun getAllSnapshot(userId: String): List<ActivityCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(checkIn: ActivityCheckInEntity)

    @Query("DELETE FROM activity_checkins WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface FinanceTransactionDao {
    @Query("SELECT * FROM finance_transactions WHERE userId = :userId ORDER BY dateKey DESC, updatedAtMillis DESC")
    fun observeAll(userId: String): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions WHERE userId = :userId ORDER BY dateKey DESC, updatedAtMillis DESC")
    suspend fun getAllSnapshot(userId: String): List<FinanceTransactionEntity>

    @Query("SELECT * FROM finance_transactions WHERE userId = :userId AND linkedCheckinId = :checkinId LIMIT 1")
    suspend fun findByLinkedCheckin(userId: String, checkinId: String): FinanceTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: FinanceTransactionEntity)

    @Query("DELETE FROM finance_transactions WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)

    @Query("DELETE FROM finance_transactions WHERE userId = :userId AND linkedCheckinId = :checkinId")
    suspend fun deleteByLinkedCheckin(userId: String, checkinId: String)
}

@Dao
interface DiaryEntryDao {
    @Query("SELECT * FROM diary_entries WHERE userId = :userId ORDER BY dateKey DESC, updatedAtMillis DESC")
    fun observeAll(userId: String): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries WHERE userId = :userId ORDER BY dateKey DESC, updatedAtMillis DESC")
    suspend fun getAllSnapshot(userId: String): List<DiaryEntryEntity>

    @Query("SELECT * FROM diary_entries WHERE userId = :userId AND dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(userId: String, dateKey: String): DiaryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE userId = :userId ORDER BY sortOrder ASC, priority DESC")
    fun observeAll(userId: String): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface TimetableSlotDao {
    @Query("SELECT * FROM timetable_slots WHERE userId = :userId ORDER BY dayOfWeek ASC, startMinute ASC")
    fun observeAll(userId: String): Flow<List<TimetableSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(slot: TimetableSlotEntity)

    @Query("DELETE FROM timetable_slots WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface SectionLayoutDao {
    @Query("SELECT * FROM section_layouts WHERE userId = :userId")
    fun observeAllForUser(userId: String): Flow<List<SectionLayoutEntity>>

    @Query("SELECT * FROM section_layouts WHERE userId = :userId AND sectionId = :sectionId LIMIT 1")
    fun observeForSection(userId: String, sectionId: String): Flow<SectionLayoutEntity?>

    @Query("SELECT * FROM section_layouts WHERE userId = :userId AND sectionId = :sectionId LIMIT 1")
    suspend fun getForSection(userId: String, sectionId: String): SectionLayoutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(layout: SectionLayoutEntity)
}

@Dao
interface BudgetGoalDao {
    @Query("SELECT * FROM budget_goals WHERE userId = :userId ORDER BY monthKey DESC, updatedAtMillis DESC")
    fun observeAll(userId: String): Flow<List<BudgetGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: BudgetGoalEntity)

    @Query("DELETE FROM budget_goals WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface PlacedWidgetDao {
    @Query("SELECT * FROM placed_widgets WHERE userId = :userId ORDER BY isPinned DESC, sortOrder ASC, updatedAtMillis ASC")
    fun observeAllForUser(userId: String): Flow<List<PlacedWidgetEntity>>

    @Query("SELECT * FROM placed_widgets WHERE userId = :userId AND sectionId = :sectionId ORDER BY isPinned DESC, sortOrder ASC, updatedAtMillis ASC")
    fun observeForSection(userId: String, sectionId: String): Flow<List<PlacedWidgetEntity>>

    @Query("SELECT * FROM placed_widgets WHERE userId = :userId AND sectionId = :sectionId ORDER BY isPinned DESC, sortOrder ASC")
    suspend fun getForSectionSnapshot(userId: String, sectionId: String): List<PlacedWidgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(widget: PlacedWidgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(widgets: List<PlacedWidgetEntity>)

    @Query("DELETE FROM placed_widgets WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface AiServiceDao {
    @Query("SELECT * FROM ai_services WHERE userId = :userId ORDER BY isPinned DESC, sortOrder ASC")
    fun observeAll(userId: String): Flow<List<AiServiceEntity>>

    @Query("SELECT * FROM ai_services WHERE userId = :userId ORDER BY sortOrder ASC")
    suspend fun getAllSnapshot(userId: String): List<AiServiceEntity>

    @Query("SELECT COUNT(*) FROM ai_services WHERE userId = :userId")
    suspend fun countForUser(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(service: AiServiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(services: List<AiServiceEntity>)

    @Query("DELETE FROM ai_services WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface AiChatMessageDao {
    @Query("SELECT * FROM ai_chat_messages WHERE userId = :userId ORDER BY createdAtMillis ASC")
    fun observeAll(userId: String): Flow<List<AiChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiChatMessageEntity)

    @Query("DELETE FROM ai_chat_messages WHERE userId = :userId")
    suspend fun clearAll(userId: String)
}

@Dao
interface PinnedShortcutDao {
    @Query("SELECT * FROM pinned_shortcuts WHERE userId = :userId AND sectionId = :sectionId ORDER BY sortOrder ASC, updatedAtMillis ASC")
    fun observeForSection(userId: String, sectionId: String): Flow<List<PinnedShortcutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: PinnedShortcutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shortcuts: List<PinnedShortcutEntity>)

    @Query("DELETE FROM pinned_shortcuts WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface AppHubEntryDao {
    @Query("SELECT * FROM apps_hub_entries WHERE userId = :userId ORDER BY sortOrder ASC, cachedLabel ASC")
    fun observeAll(userId: String): Flow<List<AppHubEntryEntity>>

    @Query("SELECT * FROM apps_hub_entries WHERE userId = :userId")
    suspend fun getAllSnapshot(userId: String): List<AppHubEntryEntity>

    @Query("SELECT * FROM apps_hub_entries WHERE userId = :userId AND packageName = :packageName LIMIT 1")
    suspend fun getByPackage(userId: String, packageName: String): AppHubEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AppHubEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<AppHubEntryEntity>)

    @Query("UPDATE apps_hub_entries SET lastOpenedAtMillis = 0, openCount = 0 WHERE userId = :userId")
    suspend fun clearRecentHistory(userId: String)

    @Query("UPDATE apps_hub_entries SET collectionId = '' WHERE userId = :userId AND collectionId = :collectionId")
    suspend fun clearCollectionAssignment(userId: String, collectionId: String)

    @Query("DELETE FROM apps_hub_entries WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface AppCollectionDao {
    @Query("SELECT * FROM app_collections WHERE userId = :userId ORDER BY isPinned DESC, sortOrder ASC, name ASC")
    fun observeAll(userId: String): Flow<List<AppCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(collection: AppCollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(collections: List<AppCollectionEntity>)

    @Query("DELETE FROM app_collections WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface DreamGoalDao {
    @Query("SELECT * FROM dream_goals WHERE userId = :userId ORDER BY isPinned DESC, priority DESC, updatedAtMillis DESC")
    fun observeAll(userId: String): Flow<List<DreamGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: DreamGoalEntity)

    @Query("DELETE FROM dream_goals WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}
