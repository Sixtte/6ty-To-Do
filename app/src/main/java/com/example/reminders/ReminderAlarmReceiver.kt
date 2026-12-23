package com.example.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesStore
import com.example.data.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE) ?: "Scheduled task"
        val priority = Priority.fromDb(intent.getStringExtra(ReminderScheduler.EXTRA_TASK_PRIORITY))
        val notifId = intent.getIntExtra(
            ReminderScheduler.EXTRA_NOTIFICATION_ID,
            ReminderScheduler.notificationIdForTask(taskId)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!PreferencesStore(context).getOnce().pushRemindersEnabled) return@launch

                ReminderScheduler.ensureChannel(context)

                val deepLinkIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                }
                val contentIntent = PendingIntent.getActivity(
                    context,
                    notifId,
                    deepLinkIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val completeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = ReminderScheduler.ACTION_NOTIFICATION_COMPLETE
                    putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                    putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notifId)
                }
                val completePending = PendingIntent.getBroadcast(
                    context,
                    notifId * 31 + 1,
                    completeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val snooze15Intent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = ReminderScheduler.ACTION_NOTIFICATION_SNOOZE
                    putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                    putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notifId)
                    putExtra(ReminderScheduler.EXTRA_SNOOZE_MINUTES, 15)
                }
                val snooze15Pending = PendingIntent.getBroadcast(
                    context,
                    notifId * 31 + 2,
                    snooze15Intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val snooze60Intent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = ReminderScheduler.ACTION_NOTIFICATION_SNOOZE
                    putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                    putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notifId)
                    putExtra(ReminderScheduler.EXTRA_SNOOZE_MINUTES, 60)
                }
                val snooze60Pending = PendingIntent.getBroadcast(
                    context,
                    notifId * 31 + 3,
                    snooze60Intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_6ty)
                    .setContentTitle(title)
                    .setContentText("${priority.a11yLabel} • Tap to open in Daily Tasks")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(contentIntent)
                    .addAction(0, "Complete", completePending)
                    .addAction(0, "Snooze 15m", snooze15Pending)
                    .addAction(0, "Snooze 1h", snooze60Pending)
                    .build()

                NotificationManagerCompat.from(context).notify(notifId, notification)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
