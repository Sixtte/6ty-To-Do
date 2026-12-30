package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.calendar.GoogleCalendarEventMapper
import com.example.data.AppPreferences
import com.example.data.BackupManager
import com.example.data.BackupPayload
import com.example.data.GCalSyncState
import com.example.data.RecurrenceRule
import com.example.data.TaskEntity
import com.example.ui.HomeUiState
import com.example.ui.screens.HubScreen
import com.example.ui.theme.SixtyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class GoogleCalendarSyncTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun baseTask(
        dueDate: String? = "2026-12-30",
        dueTime: String? = null,
        reminderOffsetMins: Int? = null,
        isCompleted: Boolean = false,
        title: String = "Buy groceries",
        description: String? = "Milk and eggs",
        recurrence: RecurrenceRule = RecurrenceRule.NONE,
        recurrenceEndDate: String? = null,
        recurrenceAnchorDay: Int? = null
    ) = TaskEntity(
        id = "task-1",
        categoryId = null,
        title = title,
        description = description,
        dueDate = dueDate,
        dueTime = dueTime,
        reminderOffsetMins = reminderOffsetMins,
        isCompleted = isCompleted,
        createdAt = "2026-12-29T10:00:00.000Z",
        recurrence = recurrence.dbValue,
        recurrenceEndDate = recurrenceEndDate,
        recurrenceAnchorDay = recurrenceAnchorDay
    )

    @Test
    fun undatedTask_returnsNullPayload() {
        val payload = GoogleCalendarEventMapper.buildEventJson(baseTask(dueDate = null))
        assertNull(payload)
    }

    @Test
    fun allDayTask_usesExclusiveEndDateAndDisablesDefaultReminders() {
        val json = GoogleCalendarEventMapper.buildEventJson(baseTask(dueDate = "2026-12-31"))
        assertNotNull(json)
        json!!
        assertEquals("Buy groceries", json.getString("summary"))
        assertEquals("Milk and eggs", json.getString("description"))
        assertEquals("2026-12-31", json.getJSONObject("start").getString("date"))
        assertEquals("2027-01-01", json.getJSONObject("end").getString("date"))
        assertFalse(json.getJSONObject("reminders").getBoolean("useDefault"))
        assertEquals(
            "task-1",
            json.getJSONObject("extendedProperties").getJSONObject("private").getString("sydueTaskId")
        )
    }

    @Test
    fun timedTask_handlesMidnightRolloverAndPopupReminder() {
        val json = GoogleCalendarEventMapper.buildEventJson(
            baseTask(dueDate = "2026-12-30", dueTime = "23:45", reminderOffsetMins = 15),
            timeZoneId = "UTC"
        )
        assertNotNull(json)
        json!!
        val start = json.getJSONObject("start")
        val end = json.getJSONObject("end")
        assertEquals("2026-12-30T23:45:00", start.getString("dateTime"))
        assertEquals("UTC", start.getString("timeZone"))
        assertEquals("2026-12-31T00:15:00", end.getString("dateTime"))
        assertEquals("UTC", end.getString("timeZone"))
        val overrides = json.getJSONObject("reminders").getJSONArray("overrides")
        assertEquals(1, overrides.length())
        assertEquals("popup", overrides.getJSONObject(0).getString("method"))
        assertEquals(15, overrides.getJSONObject(0).getInt("minutes"))
    }

    @Test
    fun completionPrefix_isIdempotentAndStrippedOnRestore() {
        assertEquals("Done: Buy groceries", GoogleCalendarEventMapper.formatSummary("Buy groceries", true))
        assertEquals("Done: Buy groceries", GoogleCalendarEventMapper.formatSummary("Done: Buy groceries", true))
        assertEquals("Done: Buy groceries", GoogleCalendarEventMapper.formatSummary("Done: Done: Buy groceries", true))
        assertEquals("Buy groceries", GoogleCalendarEventMapper.formatSummary("Done: Buy groceries", false))
        assertEquals("Buy groceries", GoogleCalendarEventMapper.formatSummary("Done: Done: Buy groceries", false))
    }

    @Test
    fun recurrenceRules_mapAllSupportedFrequenciesAndMonthEnd() {
        assertEquals(
            "RRULE:FREQ=DAILY",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.DAILY, null, null, isAllDay = true)
        )
        assertEquals(
            "RRULE:FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.WEEKDAYS, null, null, isAllDay = true)
        )
        assertEquals(
            "RRULE:FREQ=WEEKLY;UNTIL=20270131",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.WEEKLY, null, "2027-01-31", isAllDay = true)
        )
        assertEquals(
            "RRULE:FREQ=WEEKLY;UNTIL=20270131T235959Z",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.WEEKLY, null, "2027-01-31", isAllDay = false)
        )
        assertEquals(
            "RRULE:FREQ=MONTHLY",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.MONTHLY, 15, null, isAllDay = true)
        )
        assertEquals(
            "RRULE:FREQ=MONTHLY;BYMONTHDAY=28,29;BYSETPOS=-1",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.MONTHLY, 29, null, isAllDay = true)
        )
        assertEquals(
            "RRULE:FREQ=MONTHLY;BYMONTHDAY=28,29,30;BYSETPOS=-1",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.MONTHLY, 30, null, isAllDay = true)
        )
        assertEquals(
            "RRULE:FREQ=MONTHLY;BYMONTHDAY=28,29,30,31;BYSETPOS=-1",
            GoogleCalendarEventMapper.buildRrule(RecurrenceRule.MONTHLY, 31, null, isAllDay = true)
        )
    }

    @Test
    fun completedRecurringTask_prefixesDoneAndOmitsRecurrenceAndReminders() {
        val json = GoogleCalendarEventMapper.buildEventJson(
            baseTask(
                dueDate = "2026-12-30",
                dueTime = "09:00",
                reminderOffsetMins = 15,
                isCompleted = true,
                recurrence = RecurrenceRule.DAILY
            ),
            timeZoneId = "UTC"
        )
        assertNotNull(json)
        json!!
        assertEquals("Done: Buy groceries", json.getString("summary"))
        assertFalse(json.has("recurrence"))
        assertFalse(json.getJSONObject("reminders").has("overrides"))
    }

    @Test
    fun backupRoundTrip_preservesCalendarEventIdsWithoutAutoEnablingSync() {
        val task = baseTask().copy(
            googleCalendarEventId = "gcal-evt-42",
            gcalSyncState = GCalSyncState.SYNCED.dbValue
        )
        val payload = BackupPayload(
            version = 6,
            exportedAt = "2026-12-30T10:00:00.000Z",
            categories = emptyList(),
            tasks = listOf(task),
            subtasks = emptyList(),
            preferences = AppPreferences(
                gcalSyncEnabled = true,
                gcalAccountEmail = "alex@example.com",
                gcalLastSyncedAt = "2026-12-30T09:59:00.000Z"
            )
        )

        val encoded = BackupManager.encode(payload)
        val decoded = BackupManager.decode(encoded)
        assertEquals(6, decoded.version)
        assertEquals("gcal-evt-42", decoded.tasks.single().googleCalendarEventId)
        assertEquals(GCalSyncState.SYNCED.dbValue, decoded.tasks.single().gcalSyncState)
        assertEquals("alex@example.com", decoded.preferences.gcalAccountEmail)
        assertFalse(decoded.preferences.gcalSyncEnabled)
    }

    @Test
    fun hubScreen_showsConnectButtonWhenDisconnected() {
        var connectClicks = 0
        composeTestRule.setContent {
            SixtyTheme {
                HubScreen(
                    state = HomeUiState(preferences = AppPreferences()),
                    onSetDefaultPriority = {},
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {},
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = {},
                    notificationsGranted = true,
                    onConnectGoogleCalendar = { connectClicks++ }
                )
            }
        }
        composeTestRule.onNodeWithTag("hub_row_gcal")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_gcal_connect_button")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, connectClicks)
    }

    @Test
    fun hubScreen_showsConnectedAccountAndDisconnectDialog() {
        var disconnectConfirmed = false
        var syncClicks = 0
        composeTestRule.setContent {
            SixtyTheme {
                HubScreen(
                    state = HomeUiState(
                        preferences = AppPreferences(
                            gcalAccountEmail = "sydue.user@example.com",
                            gcalSyncEnabled = true,
                            gcalLastSyncedAt = "2026-12-30T09:30:00.000Z"
                        ),
                        gcalPendingCount = 2
                    ),
                    onSetDefaultPriority = {},
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {},
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = {},
                    notificationsGranted = true,
                    onSyncGoogleCalendarNow = { syncClicks++ },
                    onDisconnectGoogleCalendar = { disconnectConfirmed = true }
                )
            }
        }
        composeTestRule.onNodeWithTag("hub_row_gcal")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("sydue.user@example.com").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hub_gcal_status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hub_gcal_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hub_gcal_sync_now_button").performClick()
        assertEquals(1, syncClicks)

        composeTestRule.onNodeWithTag("hub_gcal_disconnect_button").performClick()
        composeTestRule.onNodeWithTag("hub_gcal_disconnect_confirm_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(disconnectConfirmed)
    }
}
