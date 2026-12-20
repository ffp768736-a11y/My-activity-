package com.example.core.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "activity_categories",
    indices = [Index(value = ["userId", "sortOrder"])]
)
data class ActivityCategoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val categoryType: String, // WORK, GYM, SKINCARE, SKILL, PLANNING, CUSTOM
    val colorHex: String,
    val iconKey: String,
    val sortOrder: Int,
    val archived: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "activity_checkins",
    indices = [Index(value = ["userId", "activityId", "dateKey"], unique = true)]
)
data class ActivityCheckInEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val activityId: String,
    val dateKey: String, // yyyy-MM-dd
    val status: String, // COMPLETED, PARTIAL, MISSED, PENDING
    val hours: Double? = null,
    val earnings: Double? = null,
    val notes: String? = null,
    val metricsJson: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "finance_transactions",
    indices = [Index(value = ["userId", "dateKey"]), Index(value = ["linkedCheckinId"])]
)
data class FinanceTransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // INCOME, EXPENSE, SAVING
    val amount: Double,
    val category: String,
    val title: String,
    val dateKey: String,
    val linkedCheckinId: String? = null,
    val notes: String? = null,
    val paymentMethod: String = "UPI",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "diary_entries",
    indices = [Index(value = ["userId", "dateKey"])]
)
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateKey: String,
    val title: String,
    val content: String,
    val mood: String,
    val thoughts: String = "",
    val achievements: String = "",
    val moments: String = "",
    val linkedActivitiesJson: String = "[]",
    val aiThought: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goals",
    indices = [Index(value = ["userId", "sortOrder"])]
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val targetDateKey: String? = null,
    val progressPercent: Int = 0,
    val priority: Int = 1,
    val sortOrder: Int = 0,
    val completed: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "timetable_slots",
    indices = [Index(value = ["userId", "dayOfWeek", "startMinute"])]
)
data class TimetableSlotEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dayOfWeek: Int, // 0 = Daily, 1..7 = Mon..Sun
    val startMinute: Int,
    val durationMinutes: Int,
    val title: String,
    val category: String,
    val reminderEnabled: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "section_layouts",
    primaryKeys = ["userId", "sectionId"]
)
data class SectionLayoutEntity(
    val userId: String,
    val sectionId: String,
    val layoutJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budget_goals",
    indices = [Index(value = ["userId", "monthKey"])]
)
data class BudgetGoalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val monthKey: String, // yyyy-MM
    val kind: String = "BUDGET", // BUDGET, SAVINGS_GOAL
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "placed_widgets",
    indices = [Index(value = ["userId", "sectionId", "sortOrder"])]
)
data class PlacedWidgetEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val sectionId: String,
    val appWidgetId: Int, // -1 for shortcut-only or built-in smart widget
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val isShortcutOnly: Boolean = false,
    val widthSpan: Int = 2, // 1 = half, 2 = full
    val heightDp: Int = 180,
    val sortOrder: Int = 0,
    val customTitle: String = "",
    val isPinned: Boolean = false,
    val placementZone: String = "BOTTOM", // TOP, BOTTOM, TRAY
    val widgetKind: String = "APP_WIDGET", // APP_WIDGET, SHORTCUT, BUILTIN_*
    val styleConfigJson: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_services",
    indices = [Index(value = ["userId", "sortOrder"])]
)
data class AiServiceEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val tagline: String,
    val packageName: String,
    val officialUrl: String,
    val accentHex: String,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0,
    val category: String = "Chat",
    val platformBadge: String = "App / Web",
    val catalogId: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_chat_messages",
    indices = [Index(value = ["userId", "createdAtMillis"])]
)
data class AiChatMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val role: String, // USER, ASSISTANT, ERROR
    val content: String,
    val tag: String = "CHAT", // CHAT, UNDERSTAND_DAY, DIARY_ANALYSIS, ACTIVITY_INSIGHTS
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pinned_shortcuts",
    indices = [Index(value = ["userId", "sectionId", "sortOrder"])]
)
data class PinnedShortcutEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val sectionId: String, // "tools", "ai_hub", "apps", etc.
    val kind: String, // "WEBSITE", "APP"
    val title: String,
    val url: String = "",
    val packageName: String = "",
    val browserPackage: String = "",
    val iconKey: String = "globe",
    val accentHex: String = "#22D3EE",
    val isPinned: Boolean = true,
    val isHidden: Boolean = false,
    val sizeMode: String = "COMPACT", // COMPACT, MEDIUM, WIDE
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "apps_hub_entries",
    indices = [Index(value = ["userId", "sortOrder"]), Index(value = ["userId", "lastOpenedAtMillis"])]
)
data class AppHubEntryEntity(
    @PrimaryKey val id: String, // "${userId}_$packageName"
    val userId: String,
    val packageName: String,
    val cachedLabel: String,
    val category: String = "Utilities",
    val collectionId: String = "",
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isMusicApp: Boolean = false,
    val sizeMode: String = "COMPACT", // COMPACT, MEDIUM, WIDE
    val sortOrder: Int = 0,
    val lastOpenedAtMillis: Long = 0L,
    val openCount: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "app_collections",
    indices = [Index(value = ["userId", "sortOrder"])]
)
data class AppCollectionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val accentHex: String = "#22D3EE",
    val isPinned: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "dream_goals",
    indices = [Index(value = ["userId", "status", "priority"])]
)
data class DreamGoalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String = "",
    val imageUri: String? = null,
    val targetDateKey: String? = null,
    val category: String = "Personal",
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, POSTPONED
    val progressPercent: Int = 0,
    val isPinned: Boolean = false,
    val priority: Int = 2, // 1=Low, 2=Medium, 3=High, 4=Critical
    val milestonesJson: String = "[]",
    val updatesJson: String = "[]",
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
