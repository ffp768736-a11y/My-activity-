package com.example.features.diary

import com.example.core.data.local.db.DreamGoalEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
data class DreamMilestone(
    val id: String,
    val title: String,
    val completed: Boolean = false
)

@Serializable
data class DreamUpdateEntry(
    val id: String,
    val kind: String = "UPDATE", // NOTE, UPDATE, ACHIEVEMENT
    val text: String,
    val dateKey: String,
    val createdAtMillis: Long = 0L
)

enum class DreamPriority(val level: Int, val label: String, val accentHex: String) {
    LOW(1, "Low", "#94A3B8"),
    MEDIUM(2, "Medium", "#22D3EE"),
    HIGH(3, "High", "#F59E0B"),
    CRITICAL(4, "Critical", "#FB7185");

    companion object {
        fun fromLevel(level: Int): DreamPriority =
            entries.firstOrNull { it.level == level } ?: MEDIUM
    }
}

enum class DreamStatus(val key: String, val label: String) {
    ACTIVE("ACTIVE", "Active"),
    COMPLETED("COMPLETED", "Completed"),
    POSTPONED("POSTPONED", "Postponed");

    companion object {
        fun fromKey(key: String?): DreamStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ACTIVE
    }
}

val DREAM_GOAL_CATEGORIES = listOf(
    "Personal",
    "Career",
    "Finance",
    "Health",
    "Learning",
    "Travel",
    "Creative",
    "Legacy"
)

object DreamGoalsLogic {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeMilestones(items: List<DreamMilestone>): String =
        json.encodeToString(items)

    fun decodeMilestones(raw: String?): List<DreamMilestone> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<DreamMilestone>>(raw) }.getOrDefault(emptyList())
    }

    fun encodeUpdates(items: List<DreamUpdateEntry>): String =
        json.encodeToString(items)

    fun decodeUpdates(raw: String?): List<DreamUpdateEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<DreamUpdateEntry>>(raw) }.getOrDefault(emptyList())
    }

    fun computeMilestoneProgressPercent(
        milestones: List<DreamMilestone>,
        fallbackPercent: Int
    ): Int {
        if (milestones.isEmpty()) return fallbackPercent.coerceIn(0, 100)
        val completed = milestones.count { it.completed }
        return ((completed * 100f) / milestones.size).roundToInt().coerceIn(0, 100)
    }

    fun daysRemaining(targetDateKey: String?, todayKey: String): Int? {
        val cleanTarget = targetDateKey?.trim().orEmpty()
        if (cleanTarget.isEmpty()) return null
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val targetDate = runCatching { sdf.parse(cleanTarget) }.getOrNull() ?: return null
        val todayDate = runCatching { sdf.parse(todayKey) }.getOrNull() ?: return null
        val diffMs = targetDate.time - todayDate.time
        return (diffMs / 86_400_000L).toInt()
    }

    fun filterAndSort(
        goals: List<DreamGoalEntity>,
        query: String,
        categoryFilter: String
    ): List<DreamGoalEntity> {
        val cleanQuery = query.trim()
        return goals.filter { goal ->
            val catOk = categoryFilter == "ALL" || goal.category.equals(categoryFilter, ignoreCase = true)
            val queryOk = cleanQuery.isEmpty() ||
                goal.title.contains(cleanQuery, ignoreCase = true) ||
                goal.description.contains(cleanQuery, ignoreCase = true) ||
                goal.category.contains(cleanQuery, ignoreCase = true) ||
                (goal.targetDateKey?.contains(cleanQuery, ignoreCase = true) == true)
            catOk && queryOk
        }.sortedWith(
            compareByDescending<DreamGoalEntity> { it.isPinned }
                .thenByDescending { it.priority }
                .thenByDescending { it.updatedAtMillis }
        )
    }

    fun splitByStatus(
        goals: List<DreamGoalEntity>
    ): Triple<List<DreamGoalEntity>, List<DreamGoalEntity>, List<DreamGoalEntity>> {
        val active = mutableListOf<DreamGoalEntity>()
        val completed = mutableListOf<DreamGoalEntity>()
        val postponed = mutableListOf<DreamGoalEntity>()
        goals.forEach { g ->
            when (DreamStatus.fromKey(g.status)) {
                DreamStatus.COMPLETED -> completed += g
                DreamStatus.POSTPONED -> postponed += g
                DreamStatus.ACTIVE -> active += g
            }
        }
        return Triple(active, completed, postponed)
    }
}
