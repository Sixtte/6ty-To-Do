package com.example.calendar

import com.example.data.DateUtils
import com.example.data.RecurrenceRule
import com.example.data.TaskEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure, API 24-safe mapper converting Sydue [TaskEntity] records into Google Calendar v3
 * Event JSON payloads. Avoids java.time.* so it runs cleanly on minSdk 24+.
 */
object GoogleCalendarEventMapper {

    const val DONE_PREFIX = "Done: "
    private const val DEFAULT_DURATION_MINUTES = 30
    private const val MAX_GCAL_REMINDER_MINUTES = 40_320 // 4 weeks

    fun formatSummary(title: String, isCompleted: Boolean): String {
        val cleanTitle = stripDonePrefix(title.trim())
        return if (isCompleted) "$DONE_PREFIX$cleanTitle" else cleanTitle
    }

    fun stripDonePrefix(title: String): String {
        var result = title
        while (result.startsWith(DONE_PREFIX)) {
            result = result.removePrefix(DONE_PREFIX).trimStart()
        }
        return result
    }

    fun buildRrule(
        rule: RecurrenceRule,
        anchorDayOfMonth: Int?,
        endDateKey: String?,
        isAllDay: Boolean
    ): String? {
        val base = when (rule) {
            RecurrenceRule.NONE -> return null
            RecurrenceRule.DAILY -> "RRULE:FREQ=DAILY"
            RecurrenceRule.WEEKDAYS -> "RRULE:FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
            RecurrenceRule.WEEKLY -> "RRULE:FREQ=WEEKLY"
            RecurrenceRule.MONTHLY -> when (anchorDayOfMonth?.coerceIn(1, 31)) {
                31 -> "RRULE:FREQ=MONTHLY;BYMONTHDAY=28,29,30,31;BYSETPOS=-1"
                30 -> "RRULE:FREQ=MONTHLY;BYMONTHDAY=28,29,30;BYSETPOS=-1"
                29 -> "RRULE:FREQ=MONTHLY;BYMONTHDAY=28,29;BYSETPOS=-1"
                else -> "RRULE:FREQ=MONTHLY"
            }
        }
        val compactEnd = endDateKey?.trim()?.replace("-", "")?.takeIf { it.length == 8 && it.all(Char::isDigit) }
        return if (compactEnd != null) {
            if (isAllDay) "$base;UNTIL=$compactEnd" else "$base;UNTIL=${compactEnd}T235959Z"
        } else {
            base
        }
    }

    fun buildEventJson(
        task: TaskEntity,
        timeZoneId: String = TimeZone.getDefault().id
    ): JSONObject? {
        val dueDate = task.dueDate?.takeIf { it.isNotBlank() } ?: return null
        val parsedDate = DateUtils.parseDateKey(dueDate) ?: return null
        val parsedTime = DateUtils.parseTimeKey(task.dueTime)
        val isAllDay = parsedTime == null

        val json = JSONObject()
        json.put("summary", formatSummary(task.title, task.isCompleted))
        json.put("description", task.description?.trim().orEmpty())

        if (isAllDay) {
            val endDate = DateUtils.plusDaysKey(dueDate, 1)
            json.put("start", JSONObject().put("date", dueDate))
            json.put("end", JSONObject().put("date", endDate))
        } else {
            val (hour, minute) = parsedTime
            val tz = TimeZone.getTimeZone(timeZoneId)
            val startCal = Calendar.getInstance(tz).apply {
                set(Calendar.YEAR, parsedDate.get(Calendar.YEAR))
                set(Calendar.MONTH, parsedDate.get(Calendar.MONTH))
                set(Calendar.DAY_OF_MONTH, parsedDate.get(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = (startCal.clone() as Calendar).apply {
                add(Calendar.MINUTE, DEFAULT_DURATION_MINUTES)
            }
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = tz
            }
            json.put(
                "start",
                JSONObject()
                    .put("dateTime", isoFormat.format(startCal.time))
                    .put("timeZone", timeZoneId)
            )
            json.put(
                "end",
                JSONObject()
                    .put("dateTime", isoFormat.format(endCal.time))
                    .put("timeZone", timeZoneId)
            )
        }

        // Completed occurrences stay as single events (no RRULE) so the spawned next task carries the series.
        if (!task.isCompleted && task.recurrenceEnum != RecurrenceRule.NONE) {
            val anchorDay = task.recurrenceAnchorDay ?: DateUtils.dayOfMonthFromKey(dueDate)
            val rrule = buildRrule(
                rule = task.recurrenceEnum,
                anchorDayOfMonth = anchorDay,
                endDateKey = task.recurrenceEndDate,
                isAllDay = isAllDay
            )
            if (rrule != null) {
                json.put("recurrence", JSONArray().put(rrule))
            }
        }

        val remindersJson = JSONObject().put("useDefault", false)
        if (!task.isCompleted && !isAllDay && task.reminderOffsetMins != null) {
            val clampedMinutes = task.reminderOffsetMins.coerceIn(0, MAX_GCAL_REMINDER_MINUTES)
            remindersJson.put(
                "overrides",
                JSONArray().put(
                    JSONObject()
                        .put("method", "popup")
                        .put("minutes", clampedMinutes)
                )
            )
        }
        json.put("reminders", remindersJson)

        json.put(
            "extendedProperties",
            JSONObject().put(
                "private",
                JSONObject().put("sydueTaskId", task.id)
            )
        )

        return json
    }
}
