package com.example.scheduling

import com.example.data.ExternalCalendarEventEntity
import com.example.data.PreferredWindow
import com.example.data.TaskEntity
import com.example.data.TaskWithSubTasks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ScheduleEngineTest {

    private fun refCalendar(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun task(
        id: String,
        title: String,
        dateKey: String? = "2027-01-12",
        timeKey: String? = null,
        durationMinutes: Int = 30,
        preferredWindow: PreferredWindow = PreferredWindow.ANY,
        isCompleted: Boolean = false
    ): TaskEntity = TaskEntity(
        id = id,
        title = title,
        description = null,
        priority = "NONE",
        categoryId = null,
        dueDate = dateKey,
        dueTime = timeKey,
        durationMinutes = durationMinutes,
        preferredWindow = preferredWindow.dbValue,
        reminderOffsetMins = null,
        isCompleted = isCompleted,
        sortOrder = 0.0,
        createdAt = "2027-01-01T00:00:00Z"
    )

    private fun fixedEvent(
        id: String,
        title: String,
        dateKey: String = "2027-01-12",
        startTime: String = "10:00",
        endTime: String = "11:00",
        isAllDay: Boolean = false
    ): ExternalCalendarEventEntity = ExternalCalendarEventEntity(
        id = id,
        title = title,
        description = null,
        dateKey = dateKey,
        startTime = if (isAllDay) null else startTime,
        endTime = if (isAllDay) null else endTime,
        isAllDay = isAllDay,
        htmlLink = null,
        calendarEmail = "test@example.com",
        updatedAt = "2027-01-01T00:00:00Z"
    )

    @Test
    fun mergeIntervals_mergesOverlappingAndContiguousAndDropsInvalid() {
        val merged = ScheduleEngine.mergeIntervals(
            listOf(
                TimeInterval(600, 660),
                TimeInterval(630, 720),
                TimeInterval(720, 750),
                TimeInterval(540, 540), // invalid zero length
                TimeInterval(800, 780), // invalid negative
                TimeInterval(900, 1500) // clamped to 1440
            )
        )

        assertEquals(2, merged.size)
        assertEquals(TimeInterval(600, 750), merged[0])
        assertEquals(TimeInterval(900, 1440), merged[1])
    }

    @Test
    fun buildDaySchedule_computesFreeGapsWithoutDoubleCountingOrNegatives() {
        val tasks = listOf(
            TaskWithSubTasks(task("t1", "Deep work", timeKey = "09:00", durationMinutes = 60), emptyList()),
            TaskWithSubTasks(task("t2", "Review", timeKey = "09:30", durationMinutes = 60), emptyList()), // overlaps t1
            TaskWithSubTasks(task("t3", "Untimed err", timeKey = null, durationMinutes = 30), emptyList())
        )
        val events = listOf(
            fixedEvent("e1", "Standup", startTime = "10:00", endTime = "11:00"),
            fixedEvent("e2", "Company Holiday", isAllDay = true)
        )

        val snapshot = ScheduleEngine.buildDaySchedule(
            dateKey = "2027-01-12",
            tasks = tasks,
            externalEvents = events
        )

        assertEquals(1, snapshot.allDayFixedEvents.size)
        assertEquals(1, snapshot.untimedTasks.size)
        // Busy merged interval is 09:00-11:00 (540-660). Active window 07:00-22:00 (420-1320).
        assertEquals(2, snapshot.freeGaps.size)
        assertEquals(FreeGap("2027-01-12", 420, 540), snapshot.freeGaps[0])
        assertEquals(FreeGap("2027-01-12", 660, 1320), snapshot.freeGaps[1])
        assertTrue(snapshot.freeGaps.all { it.durationMinutes > 0 })
    }

    @Test
    fun proposeSlot_shiftsAroundFixedEventAndRespectsBuffer() {
        val target = task("target", "Write proposal", dateKey = null, durationMinutes = 60)
        val existingFixed = listOf(
            fixedEvent("e1", "Design Sync", dateKey = "2027-01-12", startTime = "09:00", endTime = "10:00")
        )

        val proposal = ScheduleEngine.proposeSlot(
            task = target,
            activeTasks = listOf(target),
            externalEvents = existingFixed,
            referenceNow = refCalendar(2027, Calendar.JANUARY, 12, 8, 0),
            requestedDateKey = "2027-01-12",
            requestedTimeKey = "09:15"
        )

        assertNotNull(proposal)
        assertEquals("2027-01-12", proposal.dateKey)
        assertTrue("Expected conflict adjustment", proposal.hasConflictAdjustment)
        assertTrue(
            "Expected start >= 10:00 (600m), got ${proposal.startMinute}",
            proposal.startMinute >= 10 * 60
        )
    }

    @Test
    fun proposeSlot_respectsPreferredWindowEvening() {
        val target = task(
            "target",
            "Read book",
            dateKey = null,
            durationMinutes = 45,
            preferredWindow = PreferredWindow.EVENING
        )

        val proposal = ScheduleEngine.proposeSlot(
            task = target,
            activeTasks = listOf(target),
            externalEvents = emptyList(),
            referenceNow = refCalendar(2027, Calendar.JANUARY, 12, 9, 0)
        )

        assertEquals("2027-01-12", proposal.dateKey)
        assertTrue(
            "Evening slot should start at or after 17:00, got ${proposal.startMinute}",
            proposal.startMinute >= 17 * 60
        )
    }

    @Test
    fun proposeSlot_rollsToNextDayWhenDayIsFull() {
        val target = task("target", "Plan sprint", dateKey = null, durationMinutes = 60)
        val fullDayBlock = fixedEvent(
            "e_full",
            "All Day Workshop",
            dateKey = "2027-01-12",
            startTime = "07:00",
            endTime = "22:00"
        )

        val proposal = ScheduleEngine.proposeSlot(
            task = target,
            activeTasks = listOf(target),
            externalEvents = listOf(fullDayBlock),
            referenceNow = refCalendar(2027, Calendar.JANUARY, 12, 8, 0)
        )

        assertEquals("2027-01-13", proposal.dateKey)
        assertTrue(proposal.rolledToNextDay)
        assertEquals(7 * 60, proposal.startMinute)
        assertFalse(proposal.endMinute > 24 * 60)
    }

    @Test
    fun proposeSlot_skipAfterReturnsNextNonOverlappingSlot() {
        val target = task("target", "Errand", dateKey = null, durationMinutes = 30)
        val ref = refCalendar(2027, Calendar.JANUARY, 12, 9, 0)
        val first = ScheduleEngine.proposeSlot(
            task = target,
            activeTasks = listOf(target),
            externalEvents = emptyList(),
            referenceNow = ref
        )
        val second = ScheduleEngine.proposeSlot(
            task = target,
            activeTasks = listOf(target),
            externalEvents = emptyList(),
            referenceNow = ref,
            skipAfterDateKey = first.dateKey,
            skipAfterMinute = first.startMinute,
            searchAttempt = 1
        )

        assertTrue(
            second.dateKey > first.dateKey || second.startMinute > first.startMinute
        )
    }
}
