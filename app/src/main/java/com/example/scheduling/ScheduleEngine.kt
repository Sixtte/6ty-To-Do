package com.example.scheduling

import com.example.data.DateUtils
import com.example.data.ExternalCalendarEventEntity
import com.example.data.PreferredWindow
import com.example.data.TaskEntity
import com.example.data.TaskWithSubTasks
import java.util.Calendar

data class TimeInterval(
    val startMinute: Int,
    val endMinute: Int
) {
    val durationMinutes: Int get() = (endMinute - startMinute).coerceAtLeast(0)
    val isValid: Boolean get() = endMinute > startMinute

    fun overlaps(other: TimeInterval, bufferMinutes: Int = 0): Boolean {
        val bufferedStart = (other.startMinute - bufferMinutes).coerceAtLeast(0)
        val bufferedEnd = (other.endMinute + bufferMinutes).coerceAtMost(24 * 60)
        return startMinute < bufferedEnd && bufferedStart < endMinute
    }
}

sealed interface DayScheduleItem {
    val id: String
    val title: String
    val dateKey: String
    val startMinute: Int
    val endMinute: Int
    val isAllDay: Boolean

    data class TaskItem(
        val taskWithSubTasks: TaskWithSubTasks,
        override val dateKey: String,
        override val startMinute: Int,
        override val endMinute: Int
    ) : DayScheduleItem {
        override val id: String get() = "task_${taskWithSubTasks.task.id}"
        override val title: String get() = taskWithSubTasks.task.title
        override val isAllDay: Boolean get() = false
        val task: TaskEntity get() = taskWithSubTasks.task
    }

    data class FixedEventItem(
        val event: ExternalCalendarEventEntity,
        override val dateKey: String,
        override val startMinute: Int,
        override val endMinute: Int,
        override val isAllDay: Boolean
    ) : DayScheduleItem {
        override val id: String get() = "ext_${event.id}"
        override val title: String get() = event.title
    }
}

data class FreeGap(
    val dateKey: String,
    val startMinute: Int,
    val endMinute: Int
) {
    val durationMinutes: Int get() = (endMinute - startMinute).coerceAtLeast(0)
}

data class DayScheduleSnapshot(
    val dateKey: String,
    val windowStartMinute: Int,
    val windowEndMinute: Int,
    val allDayFixedEvents: List<DayScheduleItem.FixedEventItem>,
    val timedItems: List<DayScheduleItem>,
    val untimedTasks: List<TaskWithSubTasks>,
    val freeGaps: List<FreeGap>,
    val remainingTaskCount: Int
)

data class ConflictInfo(
    val label: String,
    val startMinute: Int,
    val endMinute: Int,
    val isFixed: Boolean
)

data class PlanProposal(
    val taskId: String,
    val taskTitle: String,
    val dateKey: String,
    val startMinute: Int,
    val endMinute: Int,
    val durationMinutes: Int,
    val hasConflictAdjustment: Boolean = false,
    val conflictSummary: String? = null,
    val rolledToNextDay: Boolean = false,
    val searchAttempt: Int = 0
) {
    val startTimeKey: String get() = DateUtils.formatTimeKey(startMinute / 60, startMinute % 60)
    val endTimeKey: String get() = DateUtils.formatTimeKey((endMinute / 60).coerceAtMost(23), endMinute % 60)

    fun formatWindow(todayKey: String = DateUtils.todayKey(), use24Hour: Boolean = true): String {
        val dateLabel = ParsedTaskInput.formatDateLabel(dateKey, todayKey)
        val startStr = ParsedTaskInput.formatTimeLabel(startTimeKey, use24Hour)
        val endStr = if (endMinute >= 24 * 60) {
            if (use24Hour) "24:00" else "12:00 AM"
        } else {
            ParsedTaskInput.formatTimeLabel(endTimeKey, use24Hour)
        }
        return "$dateLabel, $startStr–$endStr"
    }
}

/**
 * Pure-Kotlin interval merging, conflict detection, free-gap computation, and
 * preview-first slot finding within the configurable active window (07:00-22:00 default).
 */
object ScheduleEngine {

    /**
     * Merges overlapping or contiguous busy intervals, dropping invalid/empty ranges
     * and clamping safely to [0, 1440].
     */
    fun mergeIntervals(intervals: List<TimeInterval>): List<TimeInterval> {
        val clean = intervals
            .mapNotNull { interval ->
                val s = interval.startMinute.coerceIn(0, 24 * 60)
                val e = interval.endMinute.coerceIn(0, 24 * 60)
                if (e > s) TimeInterval(s, e) else null
            }
            .sortedWith(compareBy<TimeInterval> { it.startMinute }.thenBy { it.endMinute })

        if (clean.isEmpty()) return emptyList()
        val merged = mutableListOf(clean.first())
        for (i in 1 until clean.size) {
            val current = clean[i]
            val last = merged.last()
            if (current.startMinute <= last.endMinute) {
                merged[merged.lastIndex] = TimeInterval(last.startMinute, maxOf(last.endMinute, current.endMinute))
            } else {
                merged.add(current)
            }
        }
        return merged
    }

    /**
     * Computes non-overlapping free gaps inside [windowStart, windowEnd] after subtracting
     * all merged busy intervals. Zero double-counting and zero negative durations.
     */
    fun computeFreeGaps(
        dateKey: String,
        windowStart: Int,
        windowEnd: Int,
        busyIntervals: List<TimeInterval>,
        minGapMinutes: Int = 15
    ): List<FreeGap> {
        if (windowEnd <= windowStart) return emptyList()
        val clampedBusy = mergeIntervals(
            busyIntervals.map {
                TimeInterval(
                    it.startMinute.coerceAtLeast(windowStart),
                    it.endMinute.coerceAtMost(windowEnd)
                )
            }
        )
        val gaps = mutableListOf<FreeGap>()
        var cursor = windowStart
        for (busy in clampedBusy) {
            if (busy.startMinute > cursor) {
                val dur = busy.startMinute - cursor
                if (dur >= minGapMinutes) {
                    gaps.add(FreeGap(dateKey, cursor, busy.startMinute))
                }
            }
            cursor = maxOf(cursor, busy.endMinute)
        }
        if (windowEnd > cursor) {
            val dur = windowEnd - cursor
            if (dur >= minGapMinutes) {
                gaps.add(FreeGap(dateKey, cursor, windowEnd))
            }
        }
        return gaps
    }

    fun buildDaySchedule(
        dateKey: String,
        tasks: List<TaskWithSubTasks>,
        externalEvents: List<ExternalCalendarEventEntity>,
        config: ScheduleConfig = ScheduleConfig()
    ): DayScheduleSnapshot {
        val dayTasks = tasks.filter { it.task.dueDate == dateKey }
        val timedTasks = mutableListOf<DayScheduleItem.TaskItem>()
        val untimedTasks = mutableListOf<TaskWithSubTasks>()

        for (tws in dayTasks) {
            val start = parseMinutes(tws.task.dueTime)
            if (start == null) {
                if (!tws.task.isCompleted) {
                    untimedTasks.add(tws)
                }
            } else {
                val clampedEnd = (start + tws.task.safeDurationMinutes).coerceAtMost(24 * 60)
                if (clampedEnd > start) {
                    timedTasks.add(DayScheduleItem.TaskItem(tws, dateKey, start, clampedEnd))
                }
            }
        }

        val dayEvents = externalEvents.filter { it.dateKey == dateKey }
        val allDayEvents = mutableListOf<DayScheduleItem.FixedEventItem>()
        val timedEvents = mutableListOf<DayScheduleItem.FixedEventItem>()
        for (ev in dayEvents) {
            if (ev.isAllDay || ev.startTime.isNullOrBlank()) {
                allDayEvents.add(
                    DayScheduleItem.FixedEventItem(ev, dateKey, 0, 24 * 60, isAllDay = true)
                )
            } else {
                val start = parseMinutes(ev.startTime) ?: continue
                val rawEnd = parseMinutes(ev.endTime) ?: (start + 30)
                val end = rawEnd.coerceIn(start + 5, 24 * 60)
                timedEvents.add(
                    DayScheduleItem.FixedEventItem(ev, dateKey, start, end, isAllDay = false)
                )
            }
        }

        val allTimed = (timedTasks + timedEvents)
            .sortedWith(compareBy<DayScheduleItem> { it.startMinute }.thenBy { it.endMinute })

        // Expand timeline window automatically if items fall earlier or later than 07:00-22:00
        var windowStart = config.activeStartMinute
        var windowEnd = config.activeEndMinute
        allTimed.forEach { item ->
            val hourStart = (item.startMinute / 60) * 60
            val hourEnd = ((item.endMinute + 59) / 60) * 60
            windowStart = minOf(windowStart, hourStart.coerceAtLeast(0))
            windowEnd = maxOf(windowEnd, hourEnd.coerceAtMost(24 * 60))
        }

        // Only incomplete tasks + read-only external events occupy free gaps
        val busyIntervals = buildList {
            timedTasks.filter { !it.task.isCompleted }.forEach { add(TimeInterval(it.startMinute, it.endMinute)) }
            timedEvents.forEach { add(TimeInterval(it.startMinute, it.endMinute)) }
        }
        val freeGaps = computeFreeGaps(
            dateKey = dateKey,
            windowStart = windowStart,
            windowEnd = windowEnd,
            busyIntervals = busyIntervals,
            minGapMinutes = config.minFreeGapMinutes
        )

        val remainingCount = dayTasks.count { !it.task.isCompleted }
        return DayScheduleSnapshot(
            dateKey = dateKey,
            windowStartMinute = windowStart,
            windowEndMinute = windowEnd,
            allDayFixedEvents = allDayEvents,
            timedItems = allTimed,
            untimedTasks = untimedTasks,
            freeGaps = freeGaps,
            remainingTaskCount = remainingCount
        )
    }

    fun findConflicts(
        dateKey: String,
        startMinute: Int,
        endMinute: Int,
        activeTasks: List<TaskEntity>,
        externalEvents: List<ExternalCalendarEventEntity>,
        excludeTaskId: String? = null,
        bufferMinutes: Int = 0
    ): List<ConflictInfo> {
        val candidate = TimeInterval(startMinute, endMinute)
        val conflicts = mutableListOf<ConflictInfo>()

        activeTasks
            .filter { !it.isCompleted && it.id != excludeTaskId && it.dueDate == dateKey && !it.dueTime.isNullOrBlank() }
            .forEach { other ->
                val os = parseMinutes(other.dueTime) ?: return@forEach
                val oe = (os + other.safeDurationMinutes).coerceAtMost(24 * 60)
                if (candidate.overlaps(TimeInterval(os, oe), bufferMinutes)) {
                    conflicts.add(ConflictInfo(other.title, os, oe, isFixed = false))
                }
            }

        externalEvents
            .filter { !it.isAllDay && it.dateKey == dateKey && !it.startTime.isNullOrBlank() }
            .forEach { ev ->
                val os = parseMinutes(ev.startTime) ?: return@forEach
                val oe = (parseMinutes(ev.endTime) ?: (os + 30)).coerceIn(os + 5, 24 * 60)
                if (candidate.overlaps(TimeInterval(os, oe), bufferMinutes)) {
                    conflicts.add(ConflictInfo(ev.title, os, oe, isFixed = true))
                }
            }

        return conflicts.sortedBy { it.startMinute }
    }

    /**
     * Proposes a conflict-free slot for [task] inside [ScheduleConfig] active hours (default 07:00-22:00).
     * Never schedules in the past. When [skipAfterDateKey] and [skipAfterMinute] are supplied
     * (via "Next slot"), advances cleanly to the next available slot.
     */
    fun proposeSlot(
        task: TaskEntity,
        activeTasks: List<TaskEntity>,
        externalEvents: List<ExternalCalendarEventEntity>,
        referenceNow: Calendar = Calendar.getInstance(),
        config: ScheduleConfig = ScheduleConfig(),
        preferredWindowOverride: PreferredWindow? = null,
        durationOverrideMinutes: Int? = null,
        requestedDateKey: String? = null,
        requestedTimeKey: String? = null,
        skipAfterDateKey: String? = null,
        skipAfterMinute: Int? = null,
        searchAttempt: Int = 0
    ): PlanProposal {
        val todayKey = DateUtils.formatDateKey(
            referenceNow.get(Calendar.YEAR),
            referenceNow.get(Calendar.MONTH),
            referenceNow.get(Calendar.DAY_OF_MONTH)
        )
        val nowMinutes = referenceNow.get(Calendar.HOUR_OF_DAY) * 60 + referenceNow.get(Calendar.MINUTE)
        val minTodayStart = roundUpToIncrement(nowMinutes + 5, config.slotIncrementMinutes)
        val duration = (durationOverrideMinutes ?: task.safeDurationMinutes)
            .coerceIn(ScheduleConfig.MIN_DURATION_MINUTES, ScheduleConfig.MAX_DURATION_MINUTES)
        val preferred = preferredWindowOverride ?: task.preferredWindowEnum

        val initialDateKey = when {
            !skipAfterDateKey.isNullOrBlank() -> skipAfterDateKey
            !requestedDateKey.isNullOrBlank() && requestedDateKey >= todayKey -> requestedDateKey
            !task.dueDate.isNullOrBlank() && task.dueDate >= todayKey -> task.dueDate
            else -> todayKey
        }

        // 1. If the user explicitly requested a time (and we aren't stepping to "Next slot")
        val explicitTime = requestedTimeKey ?: task.dueTime
        val explicitStart = parseMinutes(explicitTime)
        if (skipAfterDateKey == null && explicitStart != null) {
            val clampedEnd = (explicitStart + duration).coerceAtMost(24 * 60)
            val isPast = initialDateKey == todayKey && explicitStart < nowMinutes
            val conflicts = findConflicts(
                dateKey = initialDateKey,
                startMinute = explicitStart,
                endMinute = clampedEnd,
                activeTasks = activeTasks,
                externalEvents = externalEvents,
                excludeTaskId = task.id,
                bufferMinutes = config.bufferMinutes
            )
            if (!isPast && conflicts.isEmpty() && clampedEnd > explicitStart) {
                return PlanProposal(
                    taskId = task.id,
                    taskTitle = task.title,
                    dateKey = initialDateKey,
                    startMinute = explicitStart,
                    endMinute = clampedEnd,
                    durationMinutes = clampedEnd - explicitStart,
                    hasConflictAdjustment = false,
                    searchAttempt = searchAttempt
                )
            }
            val reason = when {
                isPast -> "Requested time has passed"
                conflicts.isNotEmpty() -> {
                    val first = conflicts.first()
                    val tag = if (first.isFixed) " (Fixed)" else ""
                    "Overlaps ${first.label}$tag"
                }
                else -> null
            }
            val shifted = searchDays(
                startDateKey = initialDateKey,
                todayKey = todayKey,
                minTodayStart = minTodayStart,
                startSearchFromMinute = if (isPast) minTodayStart else explicitStart + config.slotIncrementMinutes,
                duration = duration,
                preferred = preferred,
                activeTasks = activeTasks,
                externalEvents = externalEvents,
                excludeTaskId = task.id,
                config = config
            )
            if (shifted != null) {
                return PlanProposal(
                    taskId = task.id,
                    taskTitle = task.title,
                    dateKey = shifted.first,
                    startMinute = shifted.second,
                    endMinute = (shifted.second + duration).coerceAtMost(24 * 60),
                    durationMinutes = duration,
                    hasConflictAdjustment = true,
                    conflictSummary = reason,
                    rolledToNextDay = shifted.first > initialDateKey,
                    searchAttempt = searchAttempt
                )
            }
        }

        // 2. General search inside preferred window (then full active window if full)
        val searchStartMin = if (skipAfterDateKey != null && skipAfterMinute != null) {
            skipAfterMinute + config.slotIncrementMinutes
        } else if (initialDateKey == todayKey) {
            minTodayStart
        } else {
            config.windowRange(preferred).first
        }

        val found = searchDays(
            startDateKey = initialDateKey,
            todayKey = todayKey,
            minTodayStart = minTodayStart,
            startSearchFromMinute = searchStartMin,
            duration = duration,
            preferred = preferred,
            activeTasks = activeTasks,
            externalEvents = externalEvents,
            excludeTaskId = task.id,
            config = config
        ) ?: searchDays(
            startDateKey = initialDateKey,
            todayKey = todayKey,
            minTodayStart = minTodayStart,
            startSearchFromMinute = if (skipAfterDateKey != null && skipAfterMinute != null) {
                skipAfterMinute + config.slotIncrementMinutes
            } else if (initialDateKey == todayKey) {
                minTodayStart
            } else {
                config.activeStartMinute
            },
            duration = duration,
            preferred = PreferredWindow.ANY,
            activeTasks = activeTasks,
            externalEvents = externalEvents,
            excludeTaskId = task.id,
            config = config
        )

        if (found != null) {
            val rolled = found.first > initialDateKey
            val note = if (rolled && skipAfterDateKey == null) {
                "No open slot left on ${ParsedTaskInput.formatDateLabel(initialDateKey, todayKey)}"
            } else {
                null
            }
            return PlanProposal(
                taskId = task.id,
                taskTitle = task.title,
                dateKey = found.first,
                startMinute = found.second,
                endMinute = (found.second + duration).coerceAtMost(24 * 60),
                durationMinutes = duration,
                hasConflictAdjustment = note != null,
                conflictSummary = note,
                rolledToNextDay = rolled,
                searchAttempt = searchAttempt
            )
        }

        // Fallback to tomorrow morning at active window start
        val fallbackDate = DateUtils.plusDaysKey(initialDateKey, 1)
        val fallbackStart = config.activeStartMinute
        return PlanProposal(
            taskId = task.id,
            taskTitle = task.title,
            dateKey = fallbackDate,
            startMinute = fallbackStart,
            endMinute = (fallbackStart + duration).coerceAtMost(config.activeEndMinute),
            durationMinutes = duration,
            hasConflictAdjustment = true,
            conflictSummary = "Schedule is full; placed at start of next day",
            rolledToNextDay = true,
            searchAttempt = searchAttempt
        )
    }

    private fun searchDays(
        startDateKey: String,
        todayKey: String,
        minTodayStart: Int,
        startSearchFromMinute: Int,
        duration: Int,
        preferred: PreferredWindow,
        activeTasks: List<TaskEntity>,
        externalEvents: List<ExternalCalendarEventEntity>,
        excludeTaskId: String?,
        config: ScheduleConfig
    ): Pair<String, Int>? {
        val windowRange = config.windowRange(preferred)
        for (dayOffset in 0 until config.maxSearchDays) {
            val dateKey = DateUtils.plusDaysKey(startDateKey, dayOffset)
            val baseStart = when {
                dayOffset == 0 -> maxOf(windowRange.first, startSearchFromMinute)
                else -> windowRange.first
            }
            val effectiveStart = if (dateKey == todayKey) {
                maxOf(baseStart, minTodayStart)
            } else {
                baseStart
            }
            var candidateStart = roundUpToIncrement(effectiveStart, config.slotIncrementMinutes)
            val latestStart = windowRange.last - duration
            if (candidateStart > latestStart) continue

            while (candidateStart <= latestStart) {
                val candidateEnd = candidateStart + duration
                val conflicts = findConflicts(
                    dateKey = dateKey,
                    startMinute = candidateStart,
                    endMinute = candidateEnd,
                    activeTasks = activeTasks,
                    externalEvents = externalEvents,
                    excludeTaskId = excludeTaskId,
                    bufferMinutes = config.bufferMinutes
                )
                if (conflicts.isEmpty()) {
                    return dateKey to candidateStart
                }
                // Jump past the earliest ending blocking event to stay fast and tidy
                val blockEnd = conflicts.maxOf { it.endMinute } + config.bufferMinutes
                candidateStart = roundUpToIncrement(
                    maxOf(candidateStart + config.slotIncrementMinutes, blockEnd),
                    config.slotIncrementMinutes
                )
            }
        }
        return null
    }

    fun parseMinutes(timeKey: String?): Int? {
        val (h, m) = DateUtils.parseTimeKey(timeKey) ?: return null
        return h * 60 + m
    }

    fun roundUpToIncrement(minute: Int, increment: Int): Int {
        if (increment <= 1) return minute.coerceIn(0, 24 * 60)
        val remainder = minute % increment
        val rounded = if (remainder == 0) minute else minute + (increment - remainder)
        return rounded.coerceIn(0, 24 * 60)
    }

    fun weekDaysForDate(dateKey: String): List<String> {
        val cal = DateUtils.parseDateKey(dateKey) ?: Calendar.getInstance()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -mondayOffset)
        return (0..6).map { offset ->
            val key = DateUtils.formatDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }
}
