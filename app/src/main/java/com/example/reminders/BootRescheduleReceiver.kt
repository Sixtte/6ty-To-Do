package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PreferencesStore
import com.example.data.SixtyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesStore(context).getOnce()
                val scheduler = ReminderScheduler(context)
                if (prefs.pushRemindersEnabled) {
                    val db = SixtyDatabase.getInstance(context)
                    scheduler.rescheduleSoonest(db.sixtyDao())
                }
                if (prefs.journalEnabled && prefs.journalReminderEnabled) {
                    scheduler.scheduleDailyJournalReminder(prefs.journalReminderTime)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
