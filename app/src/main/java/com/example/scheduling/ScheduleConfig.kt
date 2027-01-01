package com.example.scheduling

import com.example.data.PreferredWindow

/**
 * Centralized scheduling defaults. Keeping the active window here makes it easy
 * to expose user-editable working hours in Hub settings later without touching
 * scheduling math.
 */
data class ScheduleConfig(
    val activeStartMinute: Int = DEFAULT_ACTIVE_START_MINUTE, // 07:00
    val activeEndMinute: Int = DEFAULT_ACTIVE_END_MINUTE,     // 22:00
    val defaultDurationMinutes: Int = DEFAULT_DURATION_MINUTES,
    val slotIncrementMinutes: Int = 15,
    val bufferMinutes: Int = 0,
    val minFreeGapMinutes: Int = 15,
    val maxSearchDays: Int = 14
) {
    fun windowRange(preferredWindow: PreferredWindow): IntRange {
        if (preferredWindow == PreferredWindow.ANY) {
            return activeStartMinute..activeEndMinute
        }
        val start = preferredWindow.startMinute.coerceAtLeast(activeStartMinute)
        val end = preferredWindow.endMinute.coerceAtMost(activeEndMinute)
        return if (end > start) start..end else activeStartMinute..activeEndMinute
    }

    companion object {
        const val DEFAULT_ACTIVE_START_MINUTE = 7 * 60   // 07:00
        const val DEFAULT_ACTIVE_END_MINUTE = 22 * 60    // 22:00
        const val DEFAULT_DURATION_MINUTES = 30
        const val MIN_DURATION_MINUTES = 5
        const val MAX_DURATION_MINUTES = 720

        val DURATION_PRESETS: List<Int> = listOf(15, 30, 45, 60, 90)

        fun formatDuration(minutes: Int): String {
            val safe = minutes.coerceAtLeast(0)
            if (safe < 60) return "$safe min"
            val hours = safe / 60
            val rem = safe % 60
            return if (rem == 0) "$hours h" else "$hours h $rem m"
        }

        fun formatDurationCompact(minutes: Int): String {
            val safe = minutes.coerceAtLeast(0)
            if (safe < 60) return "${safe}m"
            val hours = safe / 60
            val rem = safe % 60
            return if (rem == 0) "${hours}h" else "${hours}h ${rem}m"
        }
    }
}
