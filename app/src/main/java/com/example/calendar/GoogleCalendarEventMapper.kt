package com.example.calendar

import com.example.data.DateUtils
import com.example.data.ExternalCalendarEventEntity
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
 * Event JSON payloads and parsing external (read-only Fixed) Google Calendar events.
 * Avoids java.time.* so it runs cleanly on minSdk 24+.
 */
object GoogleCalendarEventMapper {

    const val DONE_PREFIX = "Done: "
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

    /**
     * Normalizes CRLF/CR to LF while preserving internal blank lines and indentation.
     * Never emits literal "null" or "undefined".
     */
    fun normalizeDescription(raw: String?): String {
        if (raw == null) return ""
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
        val check = normalized.trim()
        if (check.isEmpty() ||
            check.equals("null", ignoreCase = true) ||
            check.equals("undefined", ignoreCase = true)
        ) {
            return ""
        }
        return normalized.trimEnd()
    }

    /**
     * Merges a task's local description with any preserved remote metadata, sync markers,
     * comment lines, or video-conference links that existed on the Google Calendar event.
     */
    fun mergeDescriptionPreservingRemoteMetadata(
        localDescription: String?,
        remoteDescription: String?
    ): String {
        val cleanLocal = normalizeDescription(localDescription)
        val cleanRemote = normalizeDescription(remoteDescription)
        if (cleanRemote.isEmpty()) return cleanLocal

        val localLowerLines = cleanLocal.lines().map { it.trim().lowercase(Locale.US) }.toSet()
        val preservedLines = cleanRemote.lines().filter { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@filter false
            if (trimmed.lowercase(Locale.US) in localLowerLines) return@filter false
            isMetadataOrMarkerLine(trimmed)
        }

        if (preservedLines.isEmpty()) return cleanLocal
        val footer = preservedLines.joinToString("\n")
        return if (cleanLocal.isEmpty()) footer else "$cleanLocal\n\n$footer"
    }

    private fun isMetadataOrMarkerLine(trimmedLine: String): Boolean {
        val lower = trimmedLine.lowercase(Locale.US)
        return lower.startsWith("sydue:") ||
            lower.startsWith("[sydue") ||
            lower.startsWith("x-sync:") ||
            lower.startsWith("<!--") ||
            lower.startsWith("//") ||
            lower.startsWith("#") ||
            lower.contains("meet.google.com/") ||
            lower.contains("zoom.us/") ||
            lower.contains("teams.microsoft.com/")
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
        timeZoneId: String = TimeZone.getDefault().id,
        remoteDescription: String? = null
    ): JSONObject? {
        val dueDate = task.dueDate?.takeIf { it.isNotBlank() } ?: return null
        val parsedDate = DateUtils.parseDateKey(dueDate) ?: return null
        val parsedTime = DateUtils.parseTimeKey(task.dueTime)
        val isAllDay = parsedTime == null

        val json = JSONObject()
        json.put("summary", formatSummary(task.title, task.isCompleted))
        val mergedDescription = mergeDescriptionPreservingRemoteMetadata(
            localDescription = task.description,
            remoteDescription = remoteDescription
        )
        json.put("description", mergedDescription)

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
                add(Calendar.MINUTE, task.safeDurationMinutes)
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

    /**
     * Parses a Google Calendar v3 `events.list` JSON response into read-only
     * [ExternalCalendarEventEntity] rows. Skips cancelled events and events originally
     * created by Sydue (`extendedProperties.private.sydueTaskId`).
     */
    fun parseExternalEventsJson(
        responseJson: JSONObject,
        calendarEmail: String?,
        nowIso: String = DateUtils.nowIsoUtc(),
        targetTimeZone: TimeZone = TimeZone.getDefault()
    ): List<ExternalCalendarEventEntity> {
        val items = responseJson.optJSONArray("items") ?: return emptyList()
        val results = mutableListOf<ExternalCalendarEventEntity>()

        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val status = obj.optString("status", "")
            if (status.equals("cancelled", ignoreCase = true)) continue

            val sydueTaskId = obj.optJSONObject("extendedProperties")
                ?.optJSONObject("private")
                ?.optString("sydueTaskId")
                ?.takeIf { it.isNotBlank() }
            if (sydueTaskId != null) continue

            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val title = obj.optString("summary").takeIf { it.isNotBlank() } ?: "Busy"
            val desc = normalizeDescription(
                if (obj.has("description") && !obj.isNull("description")) obj.optString("description") else null
            ).takeIf { it.isNotEmpty() }
            val htmlLink = if (obj.has("htmlLink") && !obj.isNull("htmlLink")) {
                obj.optString("htmlLink").takeIf { it.isNotBlank() }
            } else {
                null
            }

            val startObj = obj.optJSONObject("start") ?: continue
            val endObj = obj.optJSONObject("end")
            val startDateTimeRaw = startObj.optString("dateTime").takeIf { it.isNotBlank() }
            val startDateOnly = startObj.optString("date").takeIf { it.isNotBlank() }

            if (startDateTimeRaw != null) {
                val startCal = parseRfc3339ToLocalCalendar(startDateTimeRaw, targetTimeZone) ?: continue
                val endDateTimeRaw = endObj?.optString("dateTime")?.takeIf { it.isNotBlank() }
                val endCal = endDateTimeRaw?.let { parseRfc3339ToLocalCalendar(it, targetTimeZone) }
                    ?: (startCal.clone() as Calendar).apply { add(Calendar.MINUTE, 30) }

                val dateKey = formatCalDateKey(startCal)
                val endDateKey = formatCalDateKey(endCal)
                val startTime = DateUtils.formatTimeKey(
                    startCal.get(Calendar.HOUR_OF_DAY),
                    startCal.get(Calendar.MINUTE)
                )
                val endTime = if (endDateKey > dateKey) {
                    "23:59"
                } else {
                    DateUtils.formatTimeKey(
                        endCal.get(Calendar.HOUR_OF_DAY),
                        endCal.get(Calendar.MINUTE)
                    )
                }
                results.add(
                    ExternalCalendarEventEntity(
                        id = id,
                        title = title,
                        description = desc,
                        dateKey = dateKey,
                        startTime = startTime,
                        endTime = endTime,
                        isAllDay = false,
                        htmlLink = htmlLink,
                        calendarEmail = calendarEmail,
                        updatedAt = nowIso
                    )
                )
            } else if (startDateOnly != null) {
                results.add(
                    ExternalCalendarEventEntity(
                        id = id,
                        title = title,
                        description = desc,
                        dateKey = startDateOnly,
                        startTime = null,
                        endTime = null,
                        isAllDay = true,
                        htmlLink = htmlLink,
                        calendarEmail = calendarEmail,
                        updatedAt = nowIso
                    )
                )
            }
        }
        return results
    }

    /**
     * API 24-safe RFC 3339 parser supporting `Z`, `+HH:MM`, `-HH:MM`, and optional fractional seconds.
     */
    fun parseRfc3339ToLocalCalendar(
        raw: String,
        targetTimeZone: TimeZone = TimeZone.getDefault()
    ): Calendar? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val cleaned = trimmed.replace(Regex("""\.\d+(?=[Z+\-])"""), "")
        val normalized = when {
            cleaned.endsWith("Z", ignoreCase = true) ->
                cleaned.dropLast(1) + "+0000"
            Regex("""[+\-]\d{2}:\d{2}$""").containsMatchIn(cleaned) -> {
                val len = cleaned.length
                cleaned.substring(0, len - 3) + cleaned.substring(len - 2)
            }
            else -> return try {
                val localFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                    isLenient = false
                    timeZone = targetTimeZone
                }
                val date = localFmt.parse(cleaned) ?: return null
                Calendar.getInstance(targetTimeZone).apply { time = date }
            } catch (_: Exception) {
                null
            }
        }
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).apply {
                isLenient = false
            }
            val parsed = fmt.parse(normalized) ?: return null
            Calendar.getInstance(targetTimeZone).apply { time = parsed }
        } catch (_: Exception) {
            null
        }
    }

    fun formatUtcRfc3339(dateKey: String, endOfDay: Boolean = false): String {
        val cal = DateUtils.parseDateKey(dateKey) ?: Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, if (endOfDay) 23 else 0)
        cal.set(Calendar.MINUTE, if (endOfDay) 59 else 0)
        cal.set(Calendar.SECOND, if (endOfDay) 59 else 0)
        cal.set(Calendar.MILLISECOND, 0)
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(cal.time)
    }

    private fun formatCalDateKey(cal: Calendar): String =
        DateUtils.formatDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
}
