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
            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yesterday = isoDateFormat().format(yesterdayCal.time)
            when (dayKey) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(cal.time)
            }
        } catch (_: Exception) {
            "Earlier"
        }
    }

    fun completedSortDayKey(isoUtc: String?): String {
        if (isoUtc.isNullOrBlank()) return "0000-00-00"
        return isoUtc.take(10)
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
        // Calendar.MONDAY = 2, ..., Calendar.SUNDAY = 1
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
