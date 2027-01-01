package com.example.scheduling

import com.example.data.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ParsedTaskInput(
    val rawInput: String,
    val cleanedTitle: String,
    val detectedDateKey: String? = null,
    val detectedTimeKey: String? = null,
    val detectedDurationMinutes: Int? = null,
    val isAmPmAmbiguous: Boolean = false,
    val matchedPhrases: List<String> = emptyList(),
    val hasExplicitDate: Boolean = false,
    val hasExplicitTime: Boolean = false,
    val hasExplicitRange: Boolean = false
) {
    val hasDateOrTime: Boolean get() = detectedDateKey != null || detectedTimeKey != null
    val hasAnything: Boolean get() = hasDateOrTime || detectedDurationMinutes != null

    val canStripCleanly: Boolean
        get() = cleanedTitle.trim().length >= 2 && cleanedTitle.trim() != rawInput.trim()

    fun summaryLabel(
        todayKey: String = DateUtils.todayKey(),
        use24Hour: Boolean = true
    ): String {
        val parts = mutableListOf<String>()
        if (detectedDateKey != null) {
            parts.add(formatDateLabel(detectedDateKey, todayKey))
        }
        if (detectedTimeKey != null) {
            parts.add(formatTimeLabel(detectedTimeKey, use24Hour))
        }
        if (detectedDurationMinutes != null) {
            parts.add(ScheduleConfig.formatDuration(detectedDurationMinutes))
        }
        return parts.joinToString(", ")
    }

    companion object {
        fun formatDateLabel(dateKey: String, todayKey: String = DateUtils.todayKey()): String {
            val tomorrowKey = DateUtils.plusDaysKey(todayKey, 1)
            return when (dateKey) {
                todayKey -> "Today"
                tomorrowKey -> "Tomorrow"
                else -> DateUtils.formatFriendlyDate(dateKey).ifBlank { dateKey }
            }
        }

        fun formatTimeLabel(timeKey: String, use24Hour: Boolean = true): String {
            val (h, m) = DateUtils.parseTimeKey(timeKey) ?: return timeKey
            return if (use24Hour) {
                String.format(Locale.US, "%02d:%02d", h, m)
            } else {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                }
                SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
            }
        }
    }
}

/**
 * Pure-Kotlin, API 24-safe natural-language date, time, duration, and range parser.
 * Guards literal numbers like "Read chapter 7" and marks bare 1..12 hour expressions
 * (e.g. "at 7") as AM/PM-ambiguous so the UI can offer a one-tap flip.
 */
object NaturalLanguageTaskParser {

    private data class MatchSpan(val range: IntRange, val text: String)

    private val MONTH_MAP = mapOf(
        "jan" to 0, "january" to 0,
        "feb" to 1, "february" to 1,
        "mar" to 2, "march" to 2,
        "apr" to 3, "april" to 3,
        "may" to 4,
        "jun" to 5, "june" to 5,
        "jul" to 6, "july" to 6,
        "aug" to 7, "august" to 7,
        "sep" to 8, "sept" to 8, "september" to 8,
        "oct" to 9, "october" to 9,
        "nov" to 10, "november" to 10,
        "dec" to 11, "december" to 11
    )

    private val WEEKDAY_MAP = mapOf(
        "sun" to Calendar.SUNDAY, "sunday" to Calendar.SUNDAY,
        "mon" to Calendar.MONDAY, "monday" to Calendar.MONDAY,
        "tue" to Calendar.TUESDAY, "tues" to Calendar.TUESDAY, "tuesday" to Calendar.TUESDAY,
        "wed" to Calendar.WEDNESDAY, "wednesday" to Calendar.WEDNESDAY,
        "thu" to Calendar.THURSDAY, "thur" to Calendar.THURSDAY, "thurs" to Calendar.THURSDAY, "thursday" to Calendar.THURSDAY,
        "fri" to Calendar.FRIDAY, "friday" to Calendar.FRIDAY,
        "sat" to Calendar.SATURDAY, "saturday" to Calendar.SATURDAY
    )

    private val RANGE_REGEX = Regex(
        """(?i)(?:\bfrom\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\s*(?:to|–|-)\s*(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b"""
    )

    private val DURATION_COMPOUND_REGEX = Regex(
        """(?i)\b(?:for\s+)?(\d{1,2})\s*(?:h|hr|hrs|hour|hours)\s*(\d{1,2})\s*(?:m|min|mins|minute|minutes)?\b"""
    )

    private val DURATION_DECIMAL_HOURS_REGEX = Regex(
        """(?i)\bfor\s+(\d+(?:\.\d+)?)\s*(?:h|hr|hrs|hour|hours)\b"""
    )

    private val DURATION_HOURS_REGEX = Regex(
        """(?i)\b(?:for\s+)?(\d{1,2})\s*(?:h|hr|hrs|hour|hours)\b"""
    )

    private val DURATION_MINUTES_REGEX = Regex(
        """(?i)\b(?:for\s+)?(\d{1,3})\s*(?:m|min|mins|minute|minutes)\b"""
    )

    private val EXPLICIT_DATE_DM_REGEX = Regex(
        """(?i)\b(\d{1,2})(?:st|nd|rd|th)?\s+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)(?:\s+(\d{4}))?\b"""
    )

    private val EXPLICIT_DATE_MD_REGEX = Regex(
        """(?i)\b(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+(\d{1,2})(?:st|nd|rd|th)?(?:,?\s+(\d{4}))?\b"""
    )

    private val NUMERIC_DATE_REGEX = Regex(
        """\b(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?\b"""
    )

    private val RELATIVE_TODAY_TOMORROW_REGEX = Regex(
        """(?i)\b(tomorrow|tmr|today|tonight|this\s+morning|this\s+afternoon|this\s+evening)\b"""
    )

    private val WEEKDAY_REGEX = Regex(
        """(?i)\b(?:(next|this)\s+)?(monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)\b"""
    )

    private val TIME_KEYWORD_REGEX = Regex(
        """(?i)\b(?:at\s+)?(noon|midnight)\b"""
    )

    private val TIME_24H_REGEX = Regex(
        """(?i)(?:\bat\s+)?\b([01]?\d|2[0-3]):([0-5]\d)\s*(am|pm)?\b"""
    )

    private val TIME_AMPM_REGEX = Regex(
        """(?i)(?:\bat\s+)?\b(1[0-2]|0?[1-9])\s*(am|pm)\b"""
    )

    private val TIME_AT_HOUR_REGEX = Regex(
        """(?i)\bat\s+(1[0-2]|0?[1-9]|1[3-9]|2[0-3])\b(?!\s*(?:am|pm|:\d{2}|m\b|min|mins|minute|minutes|h\b|hr|hrs|hour|hours))"""
    )

    fun parse(
        input: String,
        referenceNow: Calendar = Calendar.getInstance(),
        locale: Locale = Locale.getDefault()
    ): ParsedTaskInput? {
        if (input.isBlank()) return null

        val spans = mutableListOf<MatchSpan>()
        val todayKey = formatCalDateKey(referenceNow)
        val nowMinutes = referenceNow.get(Calendar.HOUR_OF_DAY) * 60 + referenceNow.get(Calendar.MINUTE)

        var detectedDateKey: String? = null
        var detectedTimeKey: String? = null
        var detectedDuration: Int? = null
        var isAmbiguous = false
        var hasExplicitDate = false
        var hasExplicitTime = false
        var hasExplicitRange = false
        var inferredPartOfDay: String? = null

        fun overlapsExisting(range: IntRange): Boolean =
            spans.any { range.first <= it.range.last && it.range.first <= range.last }

        // 1. Time range ("from 2pm to 3:30pm", "14:00-15:30")
        RANGE_REGEX.findAll(input).forEach { match ->
            if (hasExplicitRange || overlapsExisting(match.range)) return@forEach
            val h1Raw = match.groupValues[1].toIntOrNull() ?: return@forEach
            val m1 = match.groupValues[2].toIntOrNull() ?: 0
            val p1 = match.groupValues[3].lowercase()
            val h2Raw = match.groupValues[4].toIntOrNull() ?: return@forEach
            val m2 = match.groupValues[5].toIntOrNull() ?: 0
            val p2 = match.groupValues[6].lowercase()

            val hasMarker = p1.isNotEmpty() || p2.isNotEmpty() ||
                match.groupValues[2].isNotEmpty() || match.groupValues[5].isNotEmpty() ||
                match.value.trimStart().startsWith("from", ignoreCase = true)
            if (!hasMarker) return@forEach
            if (m1 !in 0..59 || m2 !in 0..59) return@forEach

            val effP1 = if (p1.isNotEmpty()) p1 else if (p2.isNotEmpty() && h1Raw <= 12) p2 else ""
            val h1 = convertHour(h1Raw, effP1) ?: return@forEach
            var h2 = convertHour(h2Raw, p2.ifEmpty { effP1 }) ?: return@forEach
            val startMin = h1 * 60 + m1
            var endMin = h2 * 60 + m2
            if (endMin <= startMin && p1.isEmpty() && p2.isNotEmpty() && h1Raw in 1..11) {
                // e.g. "11 to 1pm" -> 11:00 to 13:00
                val altH1 = h1Raw
                if (altH1 * 60 + m1 < endMin) {
                    val altStart = altH1 * 60 + m1
                    detectedTimeKey = DateUtils.formatTimeKey(altH1, m1)
                    detectedDuration = (endMin - altStart).coerceIn(
                        ScheduleConfig.MIN_DURATION_MINUTES,
                        ScheduleConfig.MAX_DURATION_MINUTES
                    )
                    hasExplicitTime = true
                    hasExplicitRange = true
                    spans.add(MatchSpan(match.range, match.value))
                    return@forEach
                }
            }
            if (endMin <= startMin && p2.isEmpty() && h2Raw in 1..11) {
                h2 = h2Raw + 12
                endMin = h2 * 60 + m2
            }
            if (endMin > startMin) {
                detectedTimeKey = DateUtils.formatTimeKey(h1, m1)
                detectedDuration = (endMin - startMin).coerceIn(
                    ScheduleConfig.MIN_DURATION_MINUTES,
                    ScheduleConfig.MAX_DURATION_MINUTES
                )
                hasExplicitTime = true
                hasExplicitRange = true
                isAmbiguous = p1.isEmpty() && p2.isEmpty() && !match.value.contains(":") && h1Raw in 1..12
                spans.add(MatchSpan(match.range, match.value))
            }
        }

        // 2. Explicit durations ("for 1h 30m", "for 1.5 hours", "for 30m", "for 1 hour")
        if (detectedDuration == null) {
            DURATION_COMPOUND_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val h = match.groupValues[1].toIntOrNull() ?: 0
                val m = match.groupValues[2].toIntOrNull() ?: 0
                val total = (h * 60 + m).coerceIn(
                    ScheduleConfig.MIN_DURATION_MINUTES,
                    ScheduleConfig.MAX_DURATION_MINUTES
                )
                if (total > 0) {
                    detectedDuration = total
                    spans.add(MatchSpan(match.range, match.value))
                }
            }
        }
        if (detectedDuration == null) {
            DURATION_DECIMAL_HOURS_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val hours = match.groupValues[1].toDoubleOrNull() ?: 0.0
                val total = Math.round(hours * 60).toInt().coerceIn(
                    ScheduleConfig.MIN_DURATION_MINUTES,
                    ScheduleConfig.MAX_DURATION_MINUTES
                )
                if (total > 0) {
                    detectedDuration = total
                    spans.add(MatchSpan(match.range, match.value))
                }
            }
        }
        if (detectedDuration == null) {
            DURATION_HOURS_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val h = match.groupValues[1].toIntOrNull() ?: 0
                if (h in 1..12) {
                    detectedDuration = (h * 60).coerceIn(
                        ScheduleConfig.MIN_DURATION_MINUTES,
                        ScheduleConfig.MAX_DURATION_MINUTES
                    )
                    spans.add(MatchSpan(match.range, match.value))
                }
            }
        }
        if (detectedDuration == null) {
            DURATION_MINUTES_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val m = match.groupValues[1].toIntOrNull() ?: 0
                if (m in 5..720) {
                    detectedDuration = m
                    spans.add(MatchSpan(match.range, match.value))
                }
            }
        }

        // 3. Explicit text dates ("14 Jan", "Jan 14", "14 January 2027")
        EXPLICIT_DATE_DM_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
            val day = match.groupValues[1].toIntOrNull()
            val month = MONTH_MAP[match.groupValues[2].lowercase()]
            val explicitYear = match.groupValues[3].toIntOrNull()
            if (day != null && month != null) {
                resolveCalendarDate(day, month, explicitYear, referenceNow)?.let { dateKey ->
                    detectedDateKey = dateKey
                    hasExplicitDate = true
                    spans.add(MatchSpan(match.range, match.value))
                }
            }
        }
        if (detectedDateKey == null) {
            EXPLICIT_DATE_MD_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val month = MONTH_MAP[match.groupValues[1].lowercase()]
                val day = match.groupValues[2].toIntOrNull()
                val explicitYear = match.groupValues[3].toIntOrNull()
                if (day != null && month != null) {
                    resolveCalendarDate(day, month, explicitYear, referenceNow)?.let { dateKey ->
                        detectedDateKey = dateKey
                        hasExplicitDate = true
                        spans.add(MatchSpan(match.range, match.value))
                    }
                }
            }
        }

        // 4. Numeric locale-aware dates ("14/01", "01/14", "14/01/2027")
        if (detectedDateKey == null) {
            NUMERIC_DATE_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val first = match.groupValues[1].toIntOrNull() ?: return@let
                val second = match.groupValues[2].toIntOrNull() ?: return@let
                val yearRaw = match.groupValues[3].toIntOrNull()
                val year = when {
                    yearRaw == null -> null
                    yearRaw < 100 -> 2000 + yearRaw
                    else -> yearRaw
                }
                val preferMonthFirst = isMonthFirstLocale(locale)
                val (day, monthOneBased) = when {
                    first > 12 && second in 1..12 -> first to second
                    second > 12 && first in 1..12 -> second to first
                    preferMonthFirst -> second to first
                    else -> first to second
                }
                if (monthOneBased in 1..12 && day in 1..31) {
                    resolveCalendarDate(day, monthOneBased - 1, year, referenceNow)?.let { dateKey ->
                        detectedDateKey = dateKey
                        hasExplicitDate = true
                        spans.add(MatchSpan(match.range, match.value))
                    }
                }
            }
        }

        // 5. Relative words ("today", "tomorrow", "tonight", "this afternoon")
        if (detectedDateKey == null) {
            RELATIVE_TODAY_TOMORROW_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val token = match.groupValues[1].lowercase().replace(Regex("""\s+"""), " ")
                when (token) {
                    "tomorrow", "tmr" -> {
                        detectedDateKey = DateUtils.plusDaysKey(todayKey, 1)
                        hasExplicitDate = true
                    }
                    "today" -> {
                        detectedDateKey = todayKey
                        hasExplicitDate = true
                    }
                    "tonight" -> {
                        detectedDateKey = todayKey
                        hasExplicitDate = true
                        inferredPartOfDay = "evening"
                    }
                    "this morning" -> {
                        detectedDateKey = todayKey
                        hasExplicitDate = true
                        inferredPartOfDay = "morning"
                    }
                    "this afternoon" -> {
                        detectedDateKey = todayKey
                        hasExplicitDate = true
                        inferredPartOfDay = "afternoon"
                    }
                    "this evening" -> {
                        detectedDateKey = todayKey
                        hasExplicitDate = true
                        inferredPartOfDay = "evening"
                    }
                }
                spans.add(MatchSpan(match.range, match.value))
            }
        }

        // 6. Weekdays ("next Monday", "Friday")
        if (detectedDateKey == null) {
            WEEKDAY_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val qualifier = match.groupValues[1].lowercase()
                val dayName = match.groupValues[2].lowercase()
                val targetDow = WEEKDAY_MAP[dayName] ?: return@let
                val currentDow = referenceNow.get(Calendar.DAY_OF_WEEK)
                var delta = (targetDow - currentDow + 7) % 7
                if (delta == 0) {
                    delta = 7
                } else if (qualifier == "next" && delta <= 2) {
                    delta += 7
                }
                detectedDateKey = DateUtils.plusDaysKey(todayKey, delta)
                hasExplicitDate = true
                spans.add(MatchSpan(match.range, match.value))
            }
        }

        // 7. Time keywords ("noon", "midnight")
        if (detectedTimeKey == null) {
            TIME_KEYWORD_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                when (match.groupValues[1].lowercase()) {
                    "noon" -> detectedTimeKey = "12:00"
                    "midnight" -> detectedTimeKey = "00:00"
                }
                hasExplicitTime = true
                spans.add(MatchSpan(match.range, match.value))
            }
        }

        // 8. Time 24h / colon ("19:00", "at 7:30", "7:30pm")
        if (detectedTimeKey == null) {
            TIME_24H_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val hRaw = match.groupValues[1].toIntOrNull() ?: return@let
                val m = match.groupValues[2].toIntOrNull() ?: return@let
                val meridiem = match.groupValues[3].lowercase()
                val hour = convertHour(hRaw, meridiem) ?: return@let
                detectedTimeKey = DateUtils.formatTimeKey(hour, m)
                hasExplicitTime = true
                isAmbiguous = meridiem.isEmpty() && hRaw in 1..12 && !match.value.contains(Regex("^0"))
                spans.add(MatchSpan(match.range, match.value))
            }
        }

        // 9. Time with explicit AM/PM ("7pm", "7 am", "at 7pm")
        if (detectedTimeKey == null) {
            TIME_AMPM_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val hRaw = match.groupValues[1].toIntOrNull() ?: return@let
                val meridiem = match.groupValues[2].lowercase()
                val hour = convertHour(hRaw, meridiem) ?: return@let
                detectedTimeKey = DateUtils.formatTimeKey(hour, 0)
                hasExplicitTime = true
                isAmbiguous = false
                spans.add(MatchSpan(match.range, match.value))
            }
        }

        // 10. Bare "at <hour>" (never matches "Read chapter 7", "Room 104", etc.)
        if (detectedTimeKey == null) {
            TIME_AT_HOUR_REGEX.find(input)?.takeIf { !overlapsExisting(it.range) }?.let { match ->
                val hRaw = match.groupValues[1].toIntOrNull() ?: return@let
                if (hRaw > 12) {
                    detectedTimeKey = DateUtils.formatTimeKey(hRaw, 0)
                    hasExplicitTime = true
                    isAmbiguous = false
                } else {
                    val resolved = resolveAmbiguousHour(
                        hour12 = hRaw,
                        hasExplicitDate = hasExplicitDate,
                        dateKey = detectedDateKey,
                        todayKey = todayKey,
                        nowMinutes = nowMinutes,
                        partOfDay = inferredPartOfDay
                    )
                    detectedTimeKey = DateUtils.formatTimeKey(resolved.first, 0)
                    if (detectedDateKey == null) {
                        detectedDateKey = resolved.second
                    }
                    hasExplicitTime = true
                    isAmbiguous = true
                }
                spans.add(MatchSpan(match.range, match.value))
            }
        }

        // If an explicit time was detected without a date, infer today (or tomorrow if already passed)
        if (detectedTimeKey != null && detectedDateKey == null) {
            val (h, m) = DateUtils.parseTimeKey(detectedTimeKey) ?: (9 to 0)
            val mins = h * 60 + m
            detectedDateKey = if (mins > nowMinutes) todayKey else DateUtils.plusDaysKey(todayKey, 1)
        }

        // Part-of-day default times when no explicit time was typed
        if (detectedTimeKey == null && inferredPartOfDay != null) {
            detectedTimeKey = when (inferredPartOfDay) {
                "morning" -> "09:00"
                "afternoon" -> "14:00"
                "evening" -> "19:00"
                else -> null
            }
        }

        if (detectedDateKey == null && detectedTimeKey == null && detectedDuration == null) {
            return null
        }

        // Strip matched spans safely and clean hanging prepositions/spaces
        val cleaned = buildCleanedTitle(input, spans)
        return ParsedTaskInput(
            rawInput = input,
            cleanedTitle = cleaned,
            detectedDateKey = detectedDateKey,
            detectedTimeKey = detectedTimeKey,
            detectedDurationMinutes = detectedDuration,
            isAmPmAmbiguous = isAmbiguous,
            matchedPhrases = spans.sortedBy { it.range.first }.map { it.text.trim() },
            hasExplicitDate = hasExplicitDate,
            hasExplicitTime = hasExplicitTime,
            hasExplicitRange = hasExplicitRange
        )
    }

    /**
     * Flips an ambiguous time by 12 hours (e.g. 07:00 <-> 19:00) and moves date
     * between today and tomorrow when no explicit date was locked.
     */
    fun flipAmPm(
        parsed: ParsedTaskInput,
        referenceNow: Calendar = Calendar.getInstance()
    ): ParsedTaskInput {
        val currentTime = parsed.detectedTimeKey ?: return parsed
        val (h, m) = DateUtils.parseTimeKey(currentTime) ?: return parsed
        val flippedHour = if (h < 12) h + 12 else h - 12
        val flippedTime = DateUtils.formatTimeKey(flippedHour, m)
        val todayKey = formatCalDateKey(referenceNow)
        val nowMinutes = referenceNow.get(Calendar.HOUR_OF_DAY) * 60 + referenceNow.get(Calendar.MINUTE)
        val updatedDate = if (!parsed.hasExplicitDate) {
            if (flippedHour * 60 + m > nowMinutes) todayKey else DateUtils.plusDaysKey(todayKey, 1)
        } else {
            parsed.detectedDateKey
        }
        return parsed.copy(
            detectedTimeKey = flippedTime,
            detectedDateKey = updatedDate
        )
    }

    fun isMonthFirstLocale(locale: Locale): Boolean {
        val country = locale.country.uppercase(Locale.US)
        return country in setOf("US", "PH", "AS", "GU", "MH", "MP", "PR", "VI", "UM")
    }

    private fun resolveAmbiguousHour(
        hour12: Int,
        hasExplicitDate: Boolean,
        dateKey: String?,
        todayKey: String,
        nowMinutes: Int,
        partOfDay: String?
    ): Pair<Int, String> {
        val amHour = if (hour12 == 12) 0 else hour12
        val pmHour = if (hour12 == 12) 12 else hour12 + 12
        if (partOfDay == "evening" || partOfDay == "afternoon") {
            return pmHour to (dateKey ?: todayKey)
        }
        if (partOfDay == "morning") {
            return amHour to (dateKey ?: todayKey)
        }
        if (hasExplicitDate && dateKey != null && dateKey > todayKey) {
            // For future explicit dates, morning for 7..11, PM for 1..6
            val chosen = if (hour12 in 1..6) pmHour else amHour
            return chosen to dateKey
        }
        val amMins = amHour * 60
        val pmMins = pmHour * 60
        return when {
            amMins > nowMinutes -> amHour to (dateKey ?: todayKey)
            pmMins > nowMinutes -> pmHour to (dateKey ?: todayKey)
            else -> amHour to DateUtils.plusDaysKey(todayKey, 1)
        }
    }

    private fun convertHour(hour: Int, meridiem: String): Int? {
        return when (meridiem.lowercase()) {
            "am" -> when (hour) {
                in 1..11 -> hour
                12 -> 0
                else -> null
            }
            "pm" -> when (hour) {
                in 1..11 -> hour + 12
                12 -> 12
                else -> null
            }
            else -> if (hour in 0..23) hour else null
        }
    }

    private fun resolveCalendarDate(
        day: Int,
        monthZeroBased: Int,
        explicitYear: Int?,
        referenceNow: Calendar
    ): String? {
        val targetYear = explicitYear ?: referenceNow.get(Calendar.YEAR)
        val cal = Calendar.getInstance().apply {
            isLenient = false
            set(Calendar.YEAR, targetYear)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (day !in 1..maxDay) return null
        cal.set(Calendar.DAY_OF_MONTH, day)
        val todayKey = formatCalDateKey(referenceNow)
        var candidate = formatCalDateKey(cal)
        if (explicitYear == null && candidate < todayKey) {
            cal.add(Calendar.YEAR, 1)
            candidate = formatCalDateKey(cal)
        }
        return candidate
    }

    private fun buildCleanedTitle(input: String, spans: List<MatchSpan>): String {
        if (spans.isEmpty()) return input.trim()
        val sorted = spans.sortedBy { it.range.first }
        val sb = StringBuilder()
        var cursor = 0
        for (span in sorted) {
            if (span.range.first > cursor) {
                sb.append(input.substring(cursor, span.range.first))
            }
            if (span.range.last + 1 > cursor) {
                cursor = span.range.last + 1
            }
        }
        if (cursor < input.length) {
            sb.append(input.substring(cursor))
        }
        return sb.toString()
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""\s+(?:on|at|by|for|from)\s*$""", RegexOption.IGNORE_CASE), "")
            .trim(' ', ',', '-', '–')
    }

    private fun formatCalDateKey(cal: Calendar): String =
        DateUtils.formatDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
}
