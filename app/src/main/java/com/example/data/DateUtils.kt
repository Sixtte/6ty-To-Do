package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CalendarDayCell(
    val dateKey: String, // YYYY-MM-DD
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean
)

data class YearMonthKey(val year: Int, val monthZeroBased: Int) {
    val monthValue: Int get() = monthZeroBased + 1

    fun lengthOfMonth(): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun plusMonths(delta: Int): YearMonthKey {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, delta)
        return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun formatLabel(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatFullLabel(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }
}

enum class CompletedBucket(val order: Int, val label: String) {
    TODAY(0, "Today"),
    THIS_WEEK(1, "This week"),
    EARLIER(2, "Earlier")
}

object DateUtils {
    private fun isoDateFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private fun isoUtcDateTimeFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    fun nowIsoUtc(): String = isoUtcDateTimeFormat().format(Date())

    fun todayKey(): String = isoDateFormat().format(Date())

    fun currentYearMonth(): YearMonthKey {
        val cal = Calendar.getInstance()
        return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun yearMonthFromKey(dateKey: String): YearMonthKey {
        val cal = parseDateKey(dateKey) ?: Calendar.getInstance()
        return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun formatDateKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)

    fun parseDateKey(dateKey: String?): Calendar? {
        if (dateKey.isNullOrBlank()) return null
        return try {
            val date = isoDateFormat().parse(dateKey) ?: return null
            Calendar.getInstance().apply { time = date }
        } catch (_: Exception) {
            null
        }
    }

    fun parseTimeKey(timeKey: String?): Pair<Int, Int>? {
        if (timeKey.isNullOrBlank()) return null
        val parts = timeKey.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val min = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || min !in 0..59) return null
        return hour to min
    }

    fun formatTimeKey(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour, minute)

    fun formatFriendlyTime(timeKey: String?): String {
        val (h, m) = parseTimeKey(timeKey) ?: return ""
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }

    fun formatFriendlyDate(dateKey: String?): String {
        val cal = parseDateKey(dateKey) ?: return ""
        return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
    }

    fun formatLongDate(dateKey: String?): String {
        val cal = parseDateKey(dateKey) ?: return ""
        return SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(cal.time)
    }

    fun plusDaysKey(baseDateKey: String, deltaDays: Int): String {
        val cal = parseDateKey(baseDateKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dayOfMonthFromKey(dateKey: String?): Int? =
        parseDateKey(dateKey)?.get(Calendar.DAY_OF_MONTH)

    /**
     * Computes the next scheduled YYYY-MM-DD key for a recurring task.
     * For MONTHLY rules, [anchorDayOfMonth] preserves the original day-of-month so
     * Dec 31 -> Jan 31 -> Feb 28/29 -> Mar 31 instead of permanently drifting to the 28th.
     * Returns null if [rule] is NONE or if the next occurrence would fall after [endDateKey].
     */
    fun nextOccurrenceDateKey(
        baseDateKey: String?,
        rule: RecurrenceRule,
        referenceToday: String = todayKey(),
        anchorDayOfMonth: Int? = null,
        endDateKey: String? = null
    ): String? {
        if (rule == RecurrenceRule.NONE) return null
        val anchorKey = if (!baseDateKey.isNullOrBlank()) baseDateKey else referenceToday
        val cal = parseDateKey(anchorKey) ?: parseDateKey(referenceToday) ?: Calendar.getInstance()
        val resolvedAnchorDay = anchorDayOfMonth?.coerceIn(1, 31) ?: cal.get(Calendar.DAY_OF_MONTH)
        when (rule) {
            RecurrenceRule.NONE -> return null
            RecurrenceRule.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RecurrenceRule.WEEKDAYS -> {
                do {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                } while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                    cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                )
            }
            RecurrenceRule.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
            RecurrenceRule.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, resolvedAnchorDay.coerceAtMost(maxDay))
            }
        }
        val nextKey = formatDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return if (!endDateKey.isNullOrBlank() && nextKey > endDateKey) null else nextKey
    }

    /**
     * Generates projected future occurrence date keys (YYYY-MM-DD) strictly after the task's
     * active due date within [fromDateKey]..[toDateKey], stopping at [TaskEntity.recurrenceEndDate].
     */
    fun projectFutureOccurrences(
        baseDateKey: String?,
        rule: RecurrenceRule,
        fromDateKey: String,
        toDateKey: String,
        anchorDayOfMonth: Int? = null,
        endDateKey: String? = null,
        referenceToday: String = todayKey(),
        maxOccurrences: Int = 180
    ): List<String> {
        if (rule == RecurrenceRule.NONE || fromDateKey > toDateKey) return emptyList()
        val effectiveEnd = if (!endDateKey.isNullOrBlank() && endDateKey < toDateKey) endDateKey else toDateKey
        val activeBase = if (!baseDateKey.isNullOrBlank()) baseDateKey else referenceToday
        if (activeBase >= effectiveEnd) return emptyList()

        val resolvedAnchor = anchorDayOfMonth?.coerceIn(1, 31) ?: dayOfMonthFromKey(activeBase)
        val results = mutableListOf<String>()
        var cursor: String? = activeBase
        var iterations = 0
        while (iterations < 2000 && results.size < maxOccurrences) {
            iterations++
            val next = nextOccurrenceDateKey(
                baseDateKey = cursor,
                rule = rule,
                referenceToday = referenceToday,
                anchorDayOfMonth = resolvedAnchor,
                endDateKey = effectiveEnd
            ) ?: break
            if (next >= fromDateKey) {
                results.add(next)
            }
            cursor = next
        }
        return results
    }

    fun formatUpcomingGroupDate(dateKey: String): String {
        val today = todayKey()
        val tomorrow = plusDaysKey(today, 1)
        return when (dateKey) {
            today -> "Today"
            tomorrow -> "Tomorrow"
            else -> {
                val cal = parseDateKey(dateKey) ?: return dateKey
                val todayCal = Calendar.getInstance()
                if (cal.get(Calendar.YEAR) != todayCal.get(Calendar.YEAR)) {
                    SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(cal.time)
                } else {
                    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
                }
            }
        }
    }

    fun formatCompletedGroupDate(isoUtc: String?): String {
        if (isoUtc.isNullOrBlank()) return "Earlier"
        return try {
            val date = isoUtcDateTimeFormat().parse(isoUtc) ?: return "Earlier"
            val cal = Calendar.getInstance().apply { time = date }
            val dayKey = isoDateFormat().format(date)
            val today = todayKey()
            val yesterday = plusDaysKey(today, -1)
            when (dayKey) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(cal.time)
            }
        } catch (_: Exception) {
            "Earlier"
        }
    }

    fun completedLocalDayKey(isoUtc: String?): String {
        if (isoUtc.isNullOrBlank()) return "0000-00-00"
        return try {
            val date = isoUtcDateTimeFormat().parse(isoUtc) ?: return isoUtc.take(10)
            isoDateFormat().format(date)
        } catch (_: Exception) {
            isoUtc.take(10)
        }
    }

    fun completedSortDayKey(isoUtc: String?): String = completedLocalDayKey(isoUtc)

    fun completedBucketFor(isoUtc: String?, referenceToday: String = todayKey()): CompletedBucket {
        val dayKey = completedLocalDayKey(isoUtc)
        if (dayKey == referenceToday) return CompletedBucket.TODAY
        val weekStartKey = plusDaysKey(referenceToday, -6)
        return if (dayKey >= weekStartKey && dayKey <= referenceToday) {
            CompletedBucket.THIS_WEEK
        } else {
            CompletedBucket.EARLIER
        }
    }

    fun computeStreakDays(completedIsoDates: List<String?>, referenceToday: String = todayKey()): Int {
        val days = completedIsoDates
            .map { completedLocalDayKey(it) }
            .filter { it != "0000-00-00" && it <= referenceToday }
            .toSet()
        if (days.isEmpty()) return 0

        var cursor = if (referenceToday in days) {
            referenceToday
        } else {
            val yesterday = plusDaysKey(referenceToday, -1)
            if (yesterday in days) yesterday else return 0
        }

        var streak = 0
        while (cursor in days) {
            streak++
            cursor = plusDaysKey(cursor, -1)
        }
        return streak
    }

    fun weeklyCompletionSeries(
        completedIsoDates: List<String?>,
        referenceToday: String = todayKey()
    ): List<Pair<String, Int>> {
        val countsByDay = completedIsoDates
            .map { completedLocalDayKey(it) }
            .groupingBy { it }
            .eachCount()
        val labelFormat = SimpleDateFormat("EEE", Locale.getDefault())
        return (6 downTo 0).map { daysAgo ->
            val key = plusDaysKey(referenceToday, -daysAgo)
            val cal = parseDateKey(key)
            val shortLabel = cal?.let { labelFormat.format(it.time).take(1) } ?: "•"
            shortLabel to (countsByDay[key] ?: 0)
        }
    }

    fun isCompletedInLast7Days(isoUtc: String?, referenceToday: String = todayKey()): Boolean {
        val dayKey = completedLocalDayKey(isoUtc)
        if (dayKey == "0000-00-00") return false
        val weekStartKey = plusDaysKey(referenceToday, -6)
        return dayKey in weekStartKey..referenceToday
    }

    fun computeBestStreakDays(completedIsoDates: List<String?>): Int {
        val sortedDays = completedIsoDates
            .map { completedLocalDayKey(it) }
            .filter { it != "0000-00-00" }
            .toSortedSet()
            .toList()
        if (sortedDays.isEmpty()) return 0

        var best = 1
        var current = 1
        for (i in 1 until sortedDays.size) {
            val expectedNext = plusDaysKey(sortedDays[i - 1], 1)
            if (sortedDays[i] == expectedNext) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    /**
     * Builds a Monday-start month grid (always 5 or 6 full weeks, 35 or 42 cells).
     */
    fun buildMondayStartGrid(ym: YearMonthKey): List<CalendarDayCell> {
        val today = todayKey()
        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, ym.year)
            set(Calendar.MONTH, ym.monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dow = firstOfMonth.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalSlots = if (mondayOffset + daysInMonth > 35) 42 else 35

        val cursor = firstOfMonth.clone() as Calendar
        cursor.add(Calendar.DAY_OF_MONTH, -mondayOffset)

        val cells = ArrayList<CalendarDayCell>(totalSlots)
        repeat(totalSlots) {
            val y = cursor.get(Calendar.YEAR)
            val m = cursor.get(Calendar.MONTH)
            val d = cursor.get(Calendar.DAY_OF_MONTH)
            val key = formatDateKey(y, m, d)
            cells.add(
                CalendarDayCell(
                    dateKey = key,
                    dayOfMonth = d,
                    isCurrentMonth = (m == ym.monthZeroBased && y == ym.year),
                    isToday = (key == today)
                )
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cells
    }

    fun computeReminderTriggerMillis(
        dueDate: String?,
        dueTime: String?,
        offsetMins: Int?
    ): Long? {
        if (offsetMins == null) return null
        val cal = parseDateKey(dueDate) ?: return null
        val (hour, minute) = parseTimeKey(dueTime) ?: return null
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.MINUTE, -offsetMins)
        return cal.timeInMillis
    }

    fun formatDateTimeEpoch(epochMillis: Long): String {
        val date = Date(epochMillis)
        return SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(date)
    }
}
