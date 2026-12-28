package com.example

import com.example.data.CompletedBucket
import com.example.data.DateUtils
import com.example.data.JournalEntryEntity
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.ReminderOffset
import com.example.data.ThemeMode
import com.example.data.YearMonthKey
import com.example.ui.components.LandscapeLayerRole
import com.example.ui.components.MonthlyLandscape
import com.example.ui.components.buildDenseWordPool
import com.example.ui.components.computeLayerRevealPlan
import com.example.ui.components.extractHighlightWords
import com.example.ui.components.extractWeightedWords
import com.example.ui.components.landscapeBlueprintFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SixtyCoreLogicTest {

    @Test
    fun mondayStartGrid_december2026_startsWithNov30() {
        val grid = DateUtils.buildMondayStartGrid(YearMonthKey(2026, Calendar.DECEMBER))
        assertTrue("Expected 35 or 42 cells", grid.size == 35 || grid.size == 42)
        // Dec 1, 2026 is a Tuesday, so first cell on Monday-start grid must be Nov 30, 2026
        assertEquals("2026-11-30", grid.first().dateKey)
        assertFalse(grid.first().isCurrentMonth)
        assertEquals("2026-12-01", grid[1].dateKey)
        assertTrue(grid[1].isCurrentMonth)
        assertEquals(31, grid.count { it.isCurrentMonth })
    }

    @Test
    fun mondayStartGrid_leapYearFebruary2024_has29Days() {
        val grid = DateUtils.buildMondayStartGrid(YearMonthKey(2024, Calendar.FEBRUARY))
        assertEquals(29, grid.count { it.isCurrentMonth })
        assertTrue(grid.any { it.dateKey == "2024-02-29" && it.isCurrentMonth })
    }

    @Test
    fun yearMonthKey_rolloverForwardAndBackward() {
        val dec = YearMonthKey(2026, Calendar.DECEMBER)
        val jan = dec.plusMonths(1)
        assertEquals(2027, jan.year)
        assertEquals(Calendar.JANUARY, jan.monthZeroBased)
        val backToDec = jan.plusMonths(-1)
        assertEquals(dec, backToDec)
    }

    @Test
    fun parseTimeAndFormat_handlesValidAndInvalid() {
        assertEquals(14 to 35, DateUtils.parseTimeKey("14:35"))
        assertNull(DateUtils.parseTimeKey("25:00"))
        assertNull(DateUtils.parseTimeKey("bad"))
        assertEquals("09:05", DateUtils.formatTimeKey(9, 5))
    }

    @Test
    fun computeReminderTriggerMillis_subtractsOffsetMinutes() {
        val atDue = DateUtils.computeReminderTriggerMillis("2027-03-15", "10:00", 0)
        val minus15 = DateUtils.computeReminderTriggerMillis("2027-03-15", "10:00", 15)
        val minusHour = DateUtils.computeReminderTriggerMillis("2027-03-15", "10:00", 60)
        assertNotNull(atDue)
        assertNotNull(minus15)
        assertNotNull(minusHour)
        assertEquals(15L * 60L * 1000L, atDue!! - minus15!!)
        assertEquals(60L * 60L * 1000L, atDue - minusHour!!)
        assertNull(DateUtils.computeReminderTriggerMillis("2027-03-15", "10:00", null))
        assertNull(DateUtils.computeReminderTriggerMillis("2027-03-15", null, 15))
    }

    @Test
    fun enums_dbMappingsAndLabels() {
        assertEquals(Priority.RED, Priority.fromDb("red"))
        assertEquals(Priority.RED, Priority.fromDb("High"))
        assertEquals(Priority.AMBER, Priority.fromDb("amber"))
        assertEquals(Priority.AMBER, Priority.fromDb("medium"))
        assertEquals(Priority.GREEN, Priority.fromDb("green"))
        assertEquals(Priority.NONE, Priority.fromDb("none"))
        assertEquals(Priority.NONE, Priority.fromDb("unknown"))
        assertEquals(Priority.NONE, Priority.fromDb(null))

        assertEquals(ThemeMode.LIGHT, ThemeMode.fromDb("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromDb("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromDb("SYSTEM"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromDb(null))

        assertEquals("No reminder", ReminderOffset.formatCustom(null))
        assertEquals("At due time", ReminderOffset.formatCustom(0))
        assertEquals("15 min before", ReminderOffset.formatCustom(15))
        assertEquals("1 hour before", ReminderOffset.formatCustom(60))
        assertEquals("2 hours before", ReminderOffset.formatCustom(120))
        assertEquals("1h 30m before", ReminderOffset.formatCustom(90))
        assertEquals("1 day before", ReminderOffset.formatCustom(1440))
    }

    @Test
    fun nextOccurrenceDateKey_handlesAllRecurrenceRules() {
        assertNull(DateUtils.nextOccurrenceDateKey("2026-12-22", RecurrenceRule.NONE, "2026-12-22"))
        assertEquals("2026-12-23", DateUtils.nextOccurrenceDateKey("2026-12-22", RecurrenceRule.DAILY, "2026-12-22"))
        // Dec 18, 2026 is Friday -> next weekday must be Monday Dec 21, 2026
        assertEquals("2026-12-21", DateUtils.nextOccurrenceDateKey("2026-12-18", RecurrenceRule.WEEKDAYS, "2026-12-18"))
        assertEquals("2026-12-29", DateUtils.nextOccurrenceDateKey("2026-12-22", RecurrenceRule.WEEKLY, "2026-12-22"))
        assertEquals("2027-01-22", DateUtils.nextOccurrenceDateKey("2026-12-22", RecurrenceRule.MONTHLY, "2026-12-22"))
    }

    @Test
    fun completedBucketsStreaksAndWeeklySeries_computeAccurately() {
        val today = "2026-12-22"
        val dates = listOf(
            "2026-12-22T12:00:00.000Z",
            "2026-12-22T15:00:00.000Z",
            "2026-12-21T12:00:00.000Z",
            "2026-12-20T12:00:00.000Z",
            "2026-12-10T12:00:00.000Z"
        )
        assertEquals(CompletedBucket.TODAY, DateUtils.completedBucketFor(dates[0], today))
        assertEquals(CompletedBucket.THIS_WEEK, DateUtils.completedBucketFor(dates[2], today))
        assertEquals(CompletedBucket.EARLIER, DateUtils.completedBucketFor(dates[4], today))

        assertEquals(3, DateUtils.computeStreakDays(dates, today))
        assertEquals(0, DateUtils.computeStreakDays(listOf("2026-12-10T12:00:00.000Z"), today))

        val series = DateUtils.weeklyCompletionSeries(dates, today)
        assertEquals(7, series.size)
        assertEquals(2, series.last().second) // today has 2 completions
        assertEquals(1, series[5].second) // yesterday has 1 completion
        assertEquals(4, series.sumOf { it.second }) // excludes Dec 10

        assertTrue(DateUtils.isCompletedInLast7Days("2026-12-22T12:00:00.000Z", today))
        assertTrue(DateUtils.isCompletedInLast7Days("2026-12-16T08:00:00.000Z", today))
        assertFalse(DateUtils.isCompletedInLast7Days("2026-12-15T23:59:59.000Z", today))
        assertFalse(DateUtils.isCompletedInLast7Days(null, today))

        val historicalDates = listOf(
            "2026-12-22T10:00:00.000Z",
            "2026-12-21T10:00:00.000Z",
            "2026-12-10T10:00:00.000Z",
            "2026-12-09T10:00:00.000Z",
            "2026-12-08T10:00:00.000Z",
            "2026-12-07T10:00:00.000Z",
            "2026-12-07T18:00:00.000Z"
        )
        assertEquals(4, DateUtils.computeBestStreakDays(historicalDates))
        assertEquals(0, DateUtils.computeBestStreakDays(emptyList()))
    }

    @Test
    fun journalLandscape_has12UniqueScenesLayeredTreesAndDenseWordReuse() {
        val scenes = (1..12).map { MonthlyLandscape.forMonth(it) }
        assertEquals(12, scenes.toSet().size)
        assertEquals(MonthlyLandscape.SNOWY_ALPINE_PINES, MonthlyLandscape.forMonth(1))
        assertEquals(MonthlyLandscape.SPRING_CHERRY_ORCHARD, MonthlyLandscape.forMonth(3))
        assertEquals(MonthlyLandscape.AUTUMN_FOREST_LAKE, MonthlyLandscape.forMonth(10))
        assertEquals(MonthlyLandscape.WINTER_EVERGREEN_DUSK, MonthlyLandscape.forMonth(12))

        // Every seasonal landscape must contain multiple scenic layers with distinct colour ramps
        for (month in 1..12) {
            val bp = landscapeBlueprintFor(month)
            assertTrue("Month $month should have >= 5 layers", bp.layers.size >= 5)
            assertTrue("Month $month should include foliage", bp.layers.any { it.role == LandscapeLayerRole.FOLIAGE })
            assertTrue("Month $month should define sky word colours", bp.skyWordColorsHex.isNotEmpty())
        }

        val entries = listOf(
            JournalEntryEntity("2026-12-01", "The coffee was great", "Walk with family", "now"),
            JournalEntryEntity("2026-12-02", "Morning coffee and sun", "Family dinner", "now")
        )
        val weighted = extractWeightedWords(entries)
        assertTrue(weighted.any { it.text == "Coffee" && it.count == 2 })
        assertTrue(weighted.any { it.text == "Family" && it.count == 2 })
        assertFalse(weighted.any { it.text.equals("the", ignoreCase = true) })
        assertFalse(weighted.any { it.text.equals("and", ignoreCase = true) })
        assertEquals(2, weighted.first().count)

        // Dense reuse expands even a tiny early-month vocabulary to pack every scenic layer
        val dense = buildDenseWordPool(weighted, minPoolSize = 100)
        assertTrue(dense.size >= 100)
        assertTrue(dense.any { it.text == "Coffee" })
        assertTrue(dense.any { it.text == "Family" })

        // Highlight words for settling animation filter stop-words and cap length
        val highlights = extractHighlightWords("The morning sun and coffee", "Walking with family friends dog park", maxWords = 4)
        assertEquals(4, highlights.size)
        assertTrue(highlights.contains("Morning"))
        assertFalse(highlights.any { it.equals("The", ignoreCase = true) })
    }

    @Test
    fun journalRevealPlan_startsBlankUnlocksSkyToForegroundAndCompletes() {
        val bp = landscapeBlueprintFor(12)

        val day0 = computeLayerRevealPlan(bp, filledDays = 0, daysInMonth = 31)
        assertEquals(0, day0.unlockedStages)
        assertEquals(0f, day0.skyProgress, 0.001f)
        assertTrue(day0.layerProgress.all { it == 0f })
        assertFalse(day0.isComplete)

        val day1 = computeLayerRevealPlan(bp, filledDays = 1, daysInMonth = 31)
        assertEquals(1, day1.unlockedStages)
        assertTrue(day1.skyProgress > 0f)
        assertTrue("Later layers must stay locked on Day 1", day1.layerProgress.all { it == 0f })
        assertEquals("Sky", day1.activeStageLabel)
        assertFalse(day1.isComplete)

        val midMonth = computeLayerRevealPlan(bp, filledDays = 15, daysInMonth = 31)
        assertTrue(midMonth.unlockedStages in 2 until midMonth.totalStages)
        assertEquals(1f, midMonth.skyProgress, 0.001f)
        assertTrue("Final foreground layer should not spoil mid-month", midMonth.layerProgress.last() == 0f)

        val complete = computeLayerRevealPlan(bp, filledDays = 31, daysInMonth = 31)
        assertTrue(complete.isComplete)
        assertEquals(complete.totalStages, complete.unlockedStages)
        assertTrue(complete.layerProgress.all { it == 1f })
    }
}
