package com.example

import android.app.Application
import com.example.calendar.GoogleCalendarApiClient
import com.example.calendar.GoogleCalendarAuthManager
import com.example.calendar.GoogleCalendarSyncManager
import com.example.data.PreferencesStore
import com.example.data.SixtyDatabase
import com.example.data.SixtyRepository
import com.example.reminders.ReminderScheduler
import com.example.widget.GratitudeWidgetProvider
import com.example.widget.SixtyWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SixtyApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: SixtyRepository
        private set

    lateinit var gcalAuthManager: GoogleCalendarAuthManager
        private set

    lateinit var gcalSyncManager: GoogleCalendarSyncManager
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        val db = SixtyDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        val scheduler = ReminderScheduler(this)
        gcalAuthManager = GoogleCalendarAuthManager(this)
        gcalSyncManager = GoogleCalendarSyncManager(
            appContext = this,
            dao = db.sixtyDao(),
            prefsStore = prefs,
            authManager = gcalAuthManager,
            apiClient = GoogleCalendarApiClient()
        )
        repository = SixtyRepository(
            dao = db.sixtyDao(),
            prefsStore = prefs,
            reminderScheduler = scheduler,
            onTasksChanged = { SixtyWidgetProvider.refreshAll(this) },
            onJournalChanged = { GratitudeWidgetProvider.refreshAll(this) },
            onCalendarDataChanged = {
                appScope.launch {
                    gcalSyncManager.syncSilentlyIfEnabled()
                }
            }
        )
    }
}
