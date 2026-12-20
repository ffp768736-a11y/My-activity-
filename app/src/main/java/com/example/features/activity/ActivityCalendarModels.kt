package com.example.features.activity

import androidx.compose.runtime.Immutable
import com.example.core.data.local.db.ActivityCategoryEntity
import com.example.core.data.local.db.ActivityCheckInEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class CalendarDayState(val label: String) {
    COMPLETED("Completed"),
    PARTIAL("Partial"),
    MISSED("Missed"),
    PENDING("Pending"),
    UPCOMING("Upcoming")
}

@Serializable
@Immutable
data class ActivityMetricsPayload(
    // Work
    val workDetails: String = "",
    val focusScore: Int? = null,
    // Gym
    val exercises: String = "",
    val workoutDurationMinutes: Int? = null,
    val proteinGrams: Int? = null,
    val hydrationLiters: Double? = null,
    // Skin Care
    val morningRoutineDone: Boolean = false,
    val eveningRoutineDone: Boolean = false,
    val productsUsed: String = "",
    // Skill Development
    val skillPracticed: String = "",
    val timeSpentMinutes: Int? = null,
    val progressPercent: Int? = null,
    val progressNotes: String = "",
    // Custom & Planning
    val customFields: Map<String, String> = emptyMap()
)

object ActivityMetricsCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun encode(payload: ActivityMetricsPayload): String =
        json.encodeToString(ActivityMetricsPayload.serializer(), payload)

    fun decode(raw: String?): ActivityMetricsPayload {
        if (raw.isNullOrBlank()) return ActivityMetricsPayload()
        return runCatching {
            json.decodeFromString(ActivityMetricsPayload.serializer(), raw)
        }.getOrDefault(ActivityMetricsPayload())
    }

    fun defaultCustomFieldNames(categoryType: String): List<String> = when (categoryType) {
        "PLANNING" -> listOf("Priority Goal", "Action Steps", "Progress Target")
        else -> listOf("Focus Area", "Target Output", "Outcome / Measurement")
    }
}

@Immutable
data class CalendarDayCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val state: CalendarDayState,
    val checkIn: ActivityCheckInEntity?
)

@Immutable
data class ActivityCalendarStats(
    val totalCompleted: Int = 0,
    val totalPartial: Int = 0,
    val totalMissed: Int = 0,
    val totalPending: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val dailyCompletionPercent: Int = 0,
    val weeklyCompletionPercent: Int = 0,
    val monthlyCompletionPercent: Int = 0,
    val monthCompleted: Int = 0,
    val monthPartial: Int = 0,
    val monthMissed: Int = 0,
    val monthPending: Int = 0,
    val monthUpcoming: Int = 0,
    val monthTotalHours: Double = 0.0,
    val monthTotalEarnings: Double = 0.0,
    val monthGymMinutes: Int = 0,
    val monthAvgProtein: Int = 0,
    val monthAvgHydration: Double = 0.0,
    val monthMorningRoutines: Int = 0,
    val monthEveningRoutines: Int = 0,
    val monthSkillMinutes: Int = 0,
    val monthAvgSkillProgress: Int = 0
)

object ActivityCalendarEngine {

    private fun dateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun parseYearMonth(dateKey: String): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        val parsed = runCatching { dateFormat().parse(dateKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun formatMonthTitle(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun monthShortName(monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
    }

    fun formatFullDateDisplay(dateKey: String): String {
        val parsed = runCatching { dateFormat().parse(dateKey) }.getOrNull() ?: return dateKey
        return SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(parsed)
    }

    fun formatDayMonthLabel(dateKey: String): String {
        val parsed = runCatching { dateFormat().parse(dateKey) }.getOrNull() ?: return dateKey
        return SimpleDateFormat("dd MMM", Locale.getDefault()).format(parsed)
    }

    fun formatRelativeDateChip(dateKey: String, todayKey: String): String {
        val short = formatDayMonthLabel(dateKey)
        return when {
            dateKey == todayKey -> "Today • $short"
            dateKey > todayKey -> "$short • Upcoming"
            else -> short
        }
    }

    fun shiftMonth(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun monthPrefix(year: Int, monthZeroBased: Int): String =
        String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)

    fun resolveDayState(
        dateKey: String,
        todayKey: String,
        checkIn: ActivityCheckInEntity?
    ): CalendarDayState {
        if (dateKey > todayKey) return CalendarDayState.UPCOMING
        if (checkIn != null) {
            return when (checkIn.status.uppercase(Locale.US)) {
                "COMPLETED" -> CalendarDayState.COMPLETED
                "PARTIAL" -> CalendarDayState.PARTIAL
                "MISSED" -> CalendarDayState.MISSED
                "PENDING" -> CalendarDayState.PENDING
                else -> if (dateKey == todayKey) CalendarDayState.PENDING else CalendarDayState.MISSED
            }
        }
        return if (dateKey == todayKey) CalendarDayState.PENDING else CalendarDayState.MISSED
    }

    /**
     * Builds a Mon–Sun 7-column calendar matrix for the given year & 0-based month.
     */
    fun buildMonthCalendarGrid(
        year: Int,
        monthZeroBased: Int,
        checkInsByDate: Map<String, ActivityCheckInEntity>,
        todayKey: String
    ): List<List<CalendarDayCell>> {
        val sdf = dateFormat()
        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        // Convert Calendar.DAY_OF_WEEK (Sun=1..Sat=7) into Monday-first offset (Mon=0..Sun=6)
        val rawDow = firstOfMonth.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = if (rawDow == Calendar.SUNDAY) 6 else rawDow - Calendar.MONDAY

        val cursor = (firstOfMonth.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -mondayOffset)
        }
        val totalCells = ((mondayOffset + daysInMonth + 6) / 7) * 7
        val cells = ArrayList<CalendarDayCell>(totalCells)

        repeat(totalCells) {
            val dKey = sdf.format(cursor.time)
            val inMonth = cursor.get(Calendar.YEAR) == year && cursor.get(Calendar.MONTH) == monthZeroBased
            val dayNum = cursor.get(Calendar.DAY_OF_MONTH)
            val entry = checkInsByDate[dKey]
            val state = resolveDayState(dKey, todayKey, entry)
            cells.add(
                CalendarDayCell(
                    dateKey = dKey,
                    dayOfMonth = dayNum,
                    isCurrentMonth = inMonth,
                    state = state,
                    checkIn = entry
                )
            )
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cells.chunked(7)
    }

    fun computeStats(
        allCheckInsForActivity: List<ActivityCheckInEntity>,
        selectedYear: Int,
        selectedMonthZeroBased: Int,
        todayKey: String
    ): ActivityCalendarStats {
        val sdf = dateFormat()
        val byDate = allCheckInsForActivity.associateBy { it.dateKey }

        // Determine month metrics for the currently displayed month
        val monthCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInSelectedMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        var mCompleted = 0
        var mPartial = 0
        var mMissed = 0
        var mPending = 0
        var mUpcoming = 0

        val monthEntries = mutableListOf<ActivityCheckInEntity>()
        for (d in 1..daysInSelectedMonth) {
            val key = String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonthZeroBased + 1, d)
            val entry = byDate[key]
            if (entry != null) monthEntries.add(entry)
            when (resolveDayState(key, todayKey, entry)) {
                CalendarDayState.COMPLETED -> mCompleted++
                CalendarDayState.PARTIAL -> mPartial++
                CalendarDayState.MISSED -> mMissed++
                CalendarDayState.PENDING -> mPending++
                CalendarDayState.UPCOMING -> mUpcoming++
            }
        }
        val monthElapsedDenom = (mCompleted + mPartial + mMissed + mPending).coerceAtLeast(0)
        val monthPct = if (monthElapsedDenom == 0) {
            0
        } else {
            (((mCompleted + mPartial * 0.5) / monthElapsedDenom) * 100.0).roundToInt().coerceIn(0, 100)
        }

        // Daily %
        val todayState = resolveDayState(todayKey, todayKey, byDate[todayKey])
        val dailyPct = when (todayState) {
            CalendarDayState.COMPLETED -> 100
            CalendarDayState.PARTIAL -> 50
            else -> 0
        }

        // Weekly % (Mon..today in current week)
        val todayCal = Calendar.getInstance().apply {
            time = runCatching { sdf.parse(todayKey) }.getOrNull() ?: time
        }
        val rawDow = todayCal.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = if (rawDow == Calendar.SUNDAY) 6 else rawDow - Calendar.MONDAY
        val weekCursor = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -mondayOffset)
        }
        var weekCompletedScore = 0.0
        var weekDaysElapsed = 0
        for (i in 0..mondayOffset) {
            val wkKey = sdf.format(weekCursor.time)
            if (wkKey <= todayKey) {
                weekDaysElapsed++
                when (resolveDayState(wkKey, todayKey, byDate[wkKey])) {
                    CalendarDayState.COMPLETED -> weekCompletedScore += 1.0
                    CalendarDayState.PARTIAL -> weekCompletedScore += 0.5
                    else -> Unit
                }
            }
            weekCursor.add(Calendar.DAY_OF_YEAR, 1)
        }
        val weeklyPct = if (weekDaysElapsed == 0) 0 else ((weekCompletedScore / weekDaysElapsed) * 100.0).roundToInt().coerceIn(0, 100)

        // All-time totals & streaks
        val currentMonthStart = "${todayKey.take(7)}-01"
        val earliestLogged = allCheckInsForActivity
            .map { it.dateKey }
            .filter { it <= todayKey }
            .minOrNull()
        val trackingStart = if (earliestLogged != null && earliestLogged < currentMonthStart) {
            earliestLogged
        } else {
            currentMonthStart
        }

        val startCal = Calendar.getInstance().apply {
            time = runCatching { sdf.parse(trackingStart) }.getOrNull() ?: time
        }
        val endCal = Calendar.getInstance().apply {
            time = runCatching { sdf.parse(todayKey) }.getOrNull() ?: time
        }

        var totalCompleted = 0
        var totalPartial = 0
        var totalMissed = 0
        var totalPending = 0
        var runningStreak = 0
        var longestStreak = 0

        val scan = startCal.clone() as Calendar
        var guard = 0
        while (!scan.after(endCal) && guard < 3650) {
            guard++
            val k = sdf.format(scan.time)
            val st = resolveDayState(k, todayKey, byDate[k])
            when (st) {
                CalendarDayState.COMPLETED -> {
                    totalCompleted++
                    runningStreak++
                    if (runningStreak > longestStreak) longestStreak = runningStreak
                }
                CalendarDayState.PARTIAL -> {
                    totalPartial++
                    runningStreak = 0
                }
                CalendarDayState.MISSED -> {
                    totalMissed++
                    runningStreak = 0
                }
                CalendarDayState.PENDING -> {
                    totalPending++
                    if (k != todayKey) runningStreak = 0
                }
                CalendarDayState.UPCOMING -> Unit
            }
            scan.add(Calendar.DAY_OF_YEAR, 1)
        }

        // Current streak (consecutive COMPLETED ending today, or ending yesterday if today is still PENDING)
        var currentStreak = 0
        val back = endCal.clone() as Calendar
        if (todayState == CalendarDayState.PENDING) {
            back.add(Calendar.DAY_OF_YEAR, -1)
        }
        var backGuard = 0
        while (!back.before(startCal) && backGuard < 3650) {
            backGuard++
            val k = sdf.format(back.time)
            if (resolveDayState(k, todayKey, byDate[k]) == CalendarDayState.COMPLETED) {
                currentStreak++
                back.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        if (currentStreak > longestStreak) longestStreak = currentStreak

        // Activity-specific monthly rollups
        val payloads = monthEntries.map { it to ActivityMetricsCodec.decode(it.metricsJson) }
        val monthHours = monthEntries.sumOf { it.hours ?: 0.0 }
        val monthEarnings = monthEntries.sumOf { it.earnings ?: 0.0 }

        val gymDurations = payloads.mapNotNull { (e, p) ->
            p.workoutDurationMinutes ?: e.hours?.let { (it * 60).roundToInt() }?.takeIf { it > 0 }
        }
        val proteins = payloads.mapNotNull { (_, p) -> p.proteinGrams?.takeIf { it > 0 } }
        val hydrations = payloads.mapNotNull { (_, p) -> p.hydrationLiters?.takeIf { it > 0.0 } }

        val morningCount = payloads.count { (_, p) -> p.morningRoutineDone }
        val eveningCount = payloads.count { (_, p) -> p.eveningRoutineDone }

        val skillMinutes = payloads.mapNotNull { (e, p) ->
            p.timeSpentMinutes ?: e.hours?.let { (it * 60).roundToInt() }?.takeIf { it > 0 }
        }
        val skillProgressValues = payloads.mapNotNull { (_, p) -> p.progressPercent }

        return ActivityCalendarStats(
            totalCompleted = totalCompleted,
            totalPartial = totalPartial,
            totalMissed = totalMissed,
            totalPending = totalPending,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            dailyCompletionPercent = dailyPct,
            weeklyCompletionPercent = weeklyPct,
            monthlyCompletionPercent = monthPct,
            monthCompleted = mCompleted,
            monthPartial = mPartial,
            monthMissed = mMissed,
            monthPending = mPending,
            monthUpcoming = mUpcoming,
            monthTotalHours = monthHours,
            monthTotalEarnings = monthEarnings,
            monthGymMinutes = gymDurations.sum(),
            monthAvgProtein = if (proteins.isEmpty()) 0 else proteins.average().roundToInt(),
            monthAvgHydration = if (hydrations.isEmpty()) 0.0 else hydrations.average(),
            monthMorningRoutines = morningCount,
            monthEveningRoutines = eveningCount,
            monthSkillMinutes = skillMinutes.sum(),
            monthAvgSkillProgress = if (skillProgressValues.isEmpty()) 0 else skillProgressValues.average().roundToInt()
        )
    }

    fun summarizeCheckInForDisplay(
        category: ActivityCategoryEntity,
        checkIn: ActivityCheckInEntity
    ): String {
        val metrics = ActivityMetricsCodec.decode(checkIn.metricsJson)
        val parts = mutableListOf<String>()
        when (category.categoryType) {
            "WORK" -> {
                if ((checkIn.hours ?: 0.0) > 0.0) parts.add("${checkIn.hours}h")
                if ((checkIn.earnings ?: 0.0) > 0.0) parts.add("₹${checkIn.earnings?.toInt()}")
                if (metrics.workDetails.isNotBlank()) parts.add(metrics.workDetails.take(40))
            }
            "GYM" -> {
                if (metrics.workoutDurationMinutes != null) parts.add("${metrics.workoutDurationMinutes}m")
                else if ((checkIn.hours ?: 0.0) > 0.0) parts.add("${checkIn.hours}h")
                if (metrics.proteinGrams != null) parts.add("${metrics.proteinGrams}g protein")
                if (metrics.hydrationLiters != null) parts.add("${metrics.hydrationLiters}L water")
                if (metrics.exercises.isNotBlank()) parts.add(metrics.exercises.take(36))
            }
            "SKINCARE" -> {
                val routines = buildList {
                    if (metrics.morningRoutineDone) add("AM ✓")
                    if (metrics.eveningRoutineDone) add("PM ✓")
                }
                if (routines.isNotEmpty()) parts.add(routines.joinToString(" • "))
                if (metrics.productsUsed.isNotBlank()) parts.add(metrics.productsUsed.take(36))
            }
            "SKILL" -> {
                if (metrics.skillPracticed.isNotBlank()) parts.add(metrics.skillPracticed)
                if (metrics.timeSpentMinutes != null) parts.add("${metrics.timeSpentMinutes}m")
                else if ((checkIn.hours ?: 0.0) > 0.0) parts.add("${checkIn.hours}h")
                if (metrics.progressPercent != null) parts.add("${metrics.progressPercent}% progress")
            }
            else -> {
                if ((checkIn.hours ?: 0.0) > 0.0) parts.add("${checkIn.hours}h")
                val nonEmptyCustom = metrics.customFields.entries.filter { it.value.isNotBlank() }
                if (nonEmptyCustom.isNotEmpty()) {
                    parts.add(nonEmptyCustom.joinToString(" • ") { "${it.key}: ${it.value}" }.take(50))
                }
            }
        }
        if (parts.isEmpty() && !checkIn.notes.isNullOrBlank()) {
            parts.add(checkIn.notes.take(42))
        }
        return if (parts.isEmpty()) checkIn.status else "${checkIn.status} • ${parts.joinToString(" • ")}"
    }
}
