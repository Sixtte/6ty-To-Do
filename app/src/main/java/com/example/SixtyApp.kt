package com.example

import android.app.Application
import com.example.data.PreferencesStore
import com.example.data.SixtyDatabase
import com.example.data.SixtyRepository
import com.example.reminders.ReminderScheduler
import com.example.widget.SixtyWidgetProvider

class SixtyApp : Application() {
    lateinit var repository: SixtyRepository
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        val db = SixtyDatabase.getInstance(this)
        val prefs = PreferencesStore(this)
        val scheduler = ReminderScheduler(this)
        repository = SixtyRepository(
            dao = db.sixtyDao(),
            prefsStore = prefs,
            reminderScheduler = scheduler,
            onTasksChanged = { SixtyWidgetProvider.refreshAll(this) }
        )
    }
}
