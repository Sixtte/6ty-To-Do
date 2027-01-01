package com.example.calendar

import com.example.data.TaskEntity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleCalendarEventMapperTest {

    private fun sampleTask(
        description: String? = null,
        durationMinutes: Int = 45,
        dueDate: String? = "2027-01-15",
        dueTime: String? = "14:00"
    ): TaskEntity = TaskEntity(
        id = "task-123",
        title = "Design Review",
        description = description,
        priority = "AMBER",
        categoryId = null,
        dueDate = dueDate,
        dueTime = dueTime,
        durationMinutes = durationMinutes,
        reminderOffsetMins = 10,
        isCompleted = false,
        sortOrder = 0.0,
        createdAt = "2027-01-01T00:00:00Z"
    )

    @Test
    fun buildEventJson_usesVariableDurationAndPreservesMultilineDescription() {
        val multiline = "Agenda:\r\n  1. Overview\r\n\r\n  2. Risks\r\nNotes: check metrics"
        val task = sampleTask(description = multiline, durationMinutes = 90, dueTime = "14:00")

        val json = GoogleCalendarEventMapper.buildEventJson(task, timeZoneId = "UTC")
        assertNotNull(json)
        json!!

        val expectedDesc = "Agenda:\n  1. Overview\n\n  2. Risks\nNotes: check metrics"
        assertEquals(expectedDesc, json.getString("description"))
        assertTrue(json.getJSONObject("start").getString("dateTime").endsWith("T14:00:00"))
        assertTrue(json.getJSONObject("end").getString("dateTime").endsWith("T15:30:00"))
    }

    @Test
    fun normalizeDescription_neverEmitsNullOrUndefinedStrings() {
        assertEquals("", GoogleCalendarEventMapper.normalizeDescription(null))
        assertEquals("", GoogleCalendarEventMapper.normalizeDescription("   "))
        assertEquals("", GoogleCalendarEventMapper.normalizeDescription("null"))
        assertEquals("", GoogleCalendarEventMapper.normalizeDescription("UNDEFINED"))
        assertEquals("", GoogleCalendarEventMapper.normalizeDescription("  Null \r\n"))
    }

    @Test
    fun mergeDescriptionPreservingRemoteMetadata_keepsMarkersAndMeetLinks() {
        val remote = """
            Old body text
            sydue:version=2
            [sydue-sync] keep
            https://meet.google.com/abc-defg-hij
            // internal note
        """.trimIndent()

        val merged = GoogleCalendarEventMapper.mergeDescriptionPreservingRemoteMetadata(
            localDescription = "Updated local notes\n\nWith second paragraph",
            remoteDescription = remote
        )

        assertTrue(merged.startsWith("Updated local notes\n\nWith second paragraph"))
        assertTrue(merged.contains("sydue:version=2"))
        assertTrue(merged.contains("[sydue-sync] keep"))
        assertTrue(merged.contains("https://meet.google.com/abc-defg-hij"))
        assertTrue(merged.contains("// internal note"))
        assertFalse(merged.contains("Old body text"))
    }

    @Test
    fun parseExternalEventsJson_skipsCancelledAndSydueOwnedEvents() {
        val items = JSONArray()
            .put(
                JSONObject()
                    .put("id", "ext-1")
                    .put("status", "confirmed")
                    .put("summary", "Dentist")
                    .put("description", "Clinic B")
                    .put("htmlLink", "https://calendar.google.com/event?eid=1")
                    .put("start", JSONObject().put("dateTime", "2027-01-15T10:00:00Z"))
                    .put("end", JSONObject().put("dateTime", "2027-01-15T11:00:00Z"))
            )
            .put(
                JSONObject()
                    .put("id", "ext-cancelled")
                    .put("status", "cancelled")
                    .put("summary", "Cancelled Meeting")
                    .put("start", JSONObject().put("dateTime", "2027-01-15T12:00:00Z"))
                    .put("end", JSONObject().put("dateTime", "2027-01-15T13:00:00Z"))
            )
            .put(
                JSONObject()
                    .put("id", "ext-owned")
                    .put("status", "confirmed")
                    .put("summary", "Synced Task")
                    .put(
                        "extendedProperties",
                        JSONObject().put("private", JSONObject().put("sydueTaskId", "task-123"))
                    )
                    .put("start", JSONObject().put("dateTime", "2027-01-15T14:00:00Z"))
                    .put("end", JSONObject().put("dateTime", "2027-01-15T14:30:00Z"))
            )
            .put(
                JSONObject()
                    .put("id", "ext-allday")
                    .put("status", "confirmed")
                    .put("summary", "Bank Holiday")
                    .put("start", JSONObject().put("date", "2027-01-16"))
                    .put("end", JSONObject().put("date", "2027-01-17"))
            )

        val response = JSONObject().put("items", items)
        val parsed = GoogleCalendarEventMapper.parseExternalEventsJson(
            responseJson = response,
            calendarEmail = "me@example.com",
            nowIso = "2027-01-01T00:00:00Z",
            targetTimeZone = TimeZone.getTimeZone("UTC")
        )

        assertEquals(2, parsed.size)
        val dentist = parsed.first { it.id == "ext-1" }
        assertEquals("Dentist", dentist.title)
        assertEquals("2027-01-15", dentist.dateKey)
        assertEquals("10:00", dentist.startTime)
        assertEquals("11:00", dentist.endTime)
        assertFalse(dentist.isAllDay)

        val holiday = parsed.first { it.id == "ext-allday" }
        assertEquals("Bank Holiday", holiday.title)
        assertEquals("2027-01-16", holiday.dateKey)
        assertTrue(holiday.isAllDay)
    }
}
