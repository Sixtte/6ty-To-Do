package com.example.reminders

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.SixtyApp
import com.example.data.PreferencesStore
import com.example.data.SixtyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles interactive Complete and Snooze buttons directly from reminder notifications.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID) ?: return
        val notifId = intent.getIntExtra(
            ReminderScheduler.EXTRA_NOTIFICATION_ID,
            ReminderScheduler.notificationIdForTask(taskId)
        )
        val action = intent.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(notifId)

                val app = context.applicationContext as? SixtyApp ?: return@launch
                val dao = SixtyDatabase.getInstance(context).sixtyDao()
                val task = dao.getTaskWithSubTasksOnce(taskId)?.task ?: return@launch

                when (action) {
                    ReminderScheduler.ACTION_NOTIFICATION_COMPLETE -> {
                        if (!task.isCompleted) {
                            app.repository.markTaskCompleted(task)
                        }
                    }
                    ReminderScheduler.ACTION_NOTIFICATION_SNOOZE -> {
                        val minutes = intent.getIntExtra(ReminderScheduler.EXTRA_SNOOZE_MINUTES, 15)
                            .coerceIn(5, 1440)
                        if (!task.isCompleted && PreferencesStore(context).getOnce().pushRemindersEnabled) {
                            ReminderScheduler(context).scheduleSnooze(task, minutes)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
