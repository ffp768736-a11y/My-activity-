package com.example.core.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ActivityCategoryEntity::class,
        ActivityCheckInEntity::class,
        FinanceTransactionEntity::class,
        DiaryEntryEntity::class,
        GoalEntity::class,
        TimetableSlotEntity::class,
        SectionLayoutEntity::class,
        BudgetGoalEntity::class,
        PlacedWidgetEntity::class,
        AiServiceEntity::class,
        AiChatMessageEntity::class,
        PinnedShortcutEntity::class,
        AppHubEntryEntity::class,
        AppCollectionEntity::class,
        DreamGoalEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class PersonalOsDatabase : RoomDatabase() {
    abstract fun activityCategoryDao(): ActivityCategoryDao
    abstract fun activityCheckInDao(): ActivityCheckInDao
    abstract fun financeTransactionDao(): FinanceTransactionDao
    abstract fun diaryEntryDao(): DiaryEntryDao
    abstract fun goalDao(): GoalDao
    abstract fun timetableSlotDao(): TimetableSlotDao
    abstract fun sectionLayoutDao(): SectionLayoutDao
    abstract fun budgetGoalDao(): BudgetGoalDao
    abstract fun placedWidgetDao(): PlacedWidgetDao
    abstract fun aiServiceDao(): AiServiceDao
    abstract fun aiChatMessageDao(): AiChatMessageDao
    abstract fun pinnedShortcutDao(): PinnedShortcutDao
    abstract fun appHubEntryDao(): AppHubEntryDao
    abstract fun appCollectionDao(): AppCollectionDao
    abstract fun dreamGoalDao(): DreamGoalDao

    suspend fun ensureSeededForUser(userId: String) {
        if (userId.isBlank()) return
        val catDao = activityCategoryDao()
        if (catDao.countForUser(userId) == 0) {
            catDao.upsertAll(
                listOf(
                    ActivityCategoryEntity(
                        id = "${userId}_work",
                        userId = userId,
                        name = "Work",
                        categoryType = "WORK",
                        colorHex = "#22D3EE",
                        iconKey = "work",
                        sortOrder = 0
                    ),
                    ActivityCategoryEntity(
                        id = "${userId}_gym",
                        userId = userId,
                        name = "Gym",
                        categoryType = "GYM",
                        colorHex = "#34D399",
                        iconKey = "fitness",
                        sortOrder = 1
                    ),
                    ActivityCategoryEntity(
                        id = "${userId}_skincare",
                        userId = userId,
                        name = "Skin Care",
                        categoryType = "SKINCARE",
                        colorHex = "#FB7185",
                        iconKey = "spa",
                        sortOrder = 2
                    ),
                    ActivityCategoryEntity(
                        id = "${userId}_skill",
                        userId = userId,
                        name = "Skill Development",
                        categoryType = "SKILL",
                        colorHex = "#8B5CF6",
                        iconKey = "school",
                        sortOrder = 3
                    ),
                    ActivityCategoryEntity(
                        id = "${userId}_planning",
                        userId = userId,
                        name = "Future Planning",
                        categoryType = "PLANNING",
                        colorHex = "#FBBF24",
                        iconKey = "flag",
                        sortOrder = 4
                    )
                )
            )
        }

        val aiDao = aiServiceDao()
        val existingAi = aiDao.getAllSnapshot(userId)
        val mergedUpdates = com.example.features.aihub.AiDirectoryCatalog.mergeDirectoryUpdates(
            userId = userId,
            existing = existingAi
        )
        if (mergedUpdates.isNotEmpty()) {
            aiDao.upsertAll(mergedUpdates)
        }
    }

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE finance_transactions ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'UPI'")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN thoughts TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN achievements TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN moments TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN linkedActivitiesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN aiThought TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS budget_goals (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        targetAmount REAL NOT NULL,
                        currentAmount REAL NOT NULL,
                        monthKey TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_goals_userId_monthKey ON budget_goals(userId, monthKey)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS placed_widgets (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        sectionId TEXT NOT NULL,
                        appWidgetId INTEGER NOT NULL,
                        providerPackage TEXT NOT NULL,
                        providerClass TEXT NOT NULL,
                        label TEXT NOT NULL,
                        isShortcutOnly INTEGER NOT NULL,
                        widthSpan INTEGER NOT NULL,
                        heightDp INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        customTitle TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_placed_widgets_userId_sectionId_sortOrder ON placed_widgets(userId, sectionId, sortOrder)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ai_services (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        tagline TEXT NOT NULL,
                        packageName TEXT NOT NULL,
                        officialUrl TEXT NOT NULL,
                        accentHex TEXT NOT NULL,
                        isPinned INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        isHidden INTEGER NOT NULL,
                        isCustom INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_services_userId_sortOrder ON ai_services(userId, sortOrder)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ai_chat_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        role TEXT NOT NULL,
                        content TEXT NOT NULL,
                        tag TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_chat_messages_userId_createdAtMillis ON ai_chat_messages(userId, createdAtMillis)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pinned_shortcuts (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        sectionId TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        url TEXT NOT NULL,
                        packageName TEXT NOT NULL,
                        browserPackage TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        accentHex TEXT NOT NULL,
                        isPinned INTEGER NOT NULL,
                        isHidden INTEGER NOT NULL,
                        sizeMode TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pinned_shortcuts_userId_sectionId_sortOrder ON pinned_shortcuts(userId, sectionId, sortOrder)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE placed_widgets ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE placed_widgets ADD COLUMN placementZone TEXT NOT NULL DEFAULT 'BOTTOM'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS apps_hub_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        packageName TEXT NOT NULL,
                        cachedLabel TEXT NOT NULL,
                        category TEXT NOT NULL,
                        collectionId TEXT NOT NULL,
                        isPinned INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        isHidden INTEGER NOT NULL,
                        isMusicApp INTEGER NOT NULL,
                        sizeMode TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        lastOpenedAtMillis INTEGER NOT NULL,
                        openCount INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_apps_hub_entries_userId_sortOrder ON apps_hub_entries(userId, sortOrder)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_apps_hub_entries_userId_lastOpenedAtMillis ON apps_hub_entries(userId, lastOpenedAtMillis)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_collections (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        accentHex TEXT NOT NULL,
                        isPinned INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_app_collections_userId_sortOrder ON app_collections(userId, sortOrder)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dream_goals (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        imageUri TEXT,
                        targetDateKey TEXT,
                        category TEXT NOT NULL,
                        status TEXT NOT NULL,
                        progressPercent INTEGER NOT NULL,
                        isPinned INTEGER NOT NULL,
                        priority INTEGER NOT NULL,
                        milestonesJson TEXT NOT NULL,
                        updatesJson TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dream_goals_userId_status_priority ON dream_goals(userId, status, priority)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE placed_widgets ADD COLUMN widgetKind TEXT NOT NULL DEFAULT 'APP_WIDGET'")
                db.execSQL("ALTER TABLE placed_widgets ADD COLUMN styleConfigJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ai_services ADD COLUMN category TEXT NOT NULL DEFAULT 'Chat'")
                db.execSQL("ALTER TABLE ai_services ADD COLUMN platformBadge TEXT NOT NULL DEFAULT 'App / Web'")
                db.execSQL("ALTER TABLE ai_services ADD COLUMN catalogId TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: PersonalOsDatabase? = null

        fun getInstance(context: Context): PersonalOsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PersonalOsDatabase::class.java,
                    "my_activity_personal_os.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
