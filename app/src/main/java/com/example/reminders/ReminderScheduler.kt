package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.DateUtils
import com.example.data.SixtyDao
import com.example.data.TaskEntity
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ReminderScheduler(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "sixty_task_reminders"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_TASK_PRIORITY = "extra_task_priority"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
        const val EXTRA_OPEN_JOURNAL = "extra_open_journal"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val ACTION_NOTIFICATION_COMPLETE = "com.example.ACTION_NOTIFICATION_COMPLETE"
        const val ACTION_NOTIFICATION_SNOOZE = "com.example.ACTION_NOTIFICATION_SNOOZE"
        const val ACTION_JOURNAL_REMINDER = "com.example.JOURNAL_REMINDER"
        const val JOURNAL_NOTIFICATION_ID = 900900
        private const val MAX_QUEUED_REMINDERS = 60

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(com.example.R.string.reminder_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(com.example.R.string.reminder_channel_desc)
                        enableVibration(true)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun notificationIdForTask(taskId: String): Int =
            (taskId.hashCode() and 0x7FFFFFFF).takeIf { it > 0 } ?: 1001
    }

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleForTask(task: TaskEntity): Boolean {
        if (task.isCompleted) {
            cancelForTask(task.id, task.notificationId)
            return false
        }
        val triggerAt = DateUtils.computeReminderTriggerMillis(
            dueDate = task.dueDate,
            dueTime = task.dueTime,
            offsetMins = task.reminderOffsetMins
        ) ?: run {
            cancelForTask(task.id, task.notificationId)
            return false
        }
        val now = System.currentTimeMillis()
        if (triggerAt <= now) {
            cancelForTask(task.id, task.notificationId)
            return false
        }

        ensureChannel(context)
        val notifId = task.notificationId ?: notificationIdForTask(task.id)
        val pendingIntent = buildPendingIntent(task, notifId)
        return scheduleExactOrFallback(triggerAt, pendingIntent)
    }

    fun scheduleSnooze(task: TaskEntity, minutes: Int): Boolean {
        ensureChannel(context)
        val notifId = task.notificationId ?: notificationIdForTask(task.id)
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val pendingIntent = buildPendingIntent(task, notifId)
        return scheduleExactOrFallback(triggerAt, pendingIntent)
    }

    private fun scheduleExactOrFallback(triggerAt: Long, pendingIntent: PendingIntent): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
            true
        } catch (_: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun cancelForTask(taskId: String, existingNotificationId: Int? = null) {
        val notifId = existingNotificationId ?: notificationIdForTask(taskId)
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = "com.example.REMINDER_$taskId"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notifId)
    }

    suspend fun rescheduleSoonest(dao: SixtyDao) {
        val now = System.currentTimeMillis()
        val candidates = dao.getTasksWithRemindersOnce()
            .mapNotNull { task ->
                val trigger = DateUtils.computeReminderTriggerMillis(
                    task.dueDate,
                    task.dueTime,
                    task.reminderOffsetMins
                )
                if (trigger != null && trigger > now) task to trigger else null
            }
            .sortedBy { it.second }

        candidates.take(MAX_QUEUED_REMINDERS).forEach { (task, _) ->
            scheduleForTask(task)
        }
        candidates.drop(MAX_QUEUED_REMINDERS).forEach { (task, _) ->
            cancelForTask(task.id, task.notificationId)
        }
    }

    fun scheduleDailyJournalReminder(timeKey: String, forceNextDay: Boolean = false): Boolean {
        val triggerAt = computeNextJournalTriggerMillis(timeKey, forceNextDay) ?: return false
        ensureChannel(context)
        val pendingIntent = buildJournalPendingIntent()
        return scheduleExactOrFallback(triggerAt, pendingIntent)
    }

    fun cancelDailyJournalReminder() {
        val pendingIntent = buildJournalPendingIntent()
        alarmManager.cancel(pendingIntent)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(JOURNAL_NOTIFICATION_ID)
    }

    private fun buildJournalPendingIntent(): PendingIntent {
        val intent = Intent(context, JournalReminderReceiver::class.java).apply {
            action = ACTION_JOURNAL_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            JOURNAL_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun computeNextJournalTriggerMillis(timeKey: String, forceNextDay: Boolean): Long? {
        val parsed = DateUtils.parseTimeKey(timeKey)
        val localTime = if (parsed != null) LocalTime.of(parsed.first, parsed.second) else LocalTime.of(20, 0)
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        var target = now.toLocalDate().atTime(localTime)
        if (forceNextDay || !target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.atZone(zone).toInstant().toEpochMilli()
    }

    private fun buildPendingIntent(task: TaskEntity, notifId: Int): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = "com.example.REMINDER_${task.id}"
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_TITLE, task.title)
            putExtra(EXTRA_TASK_PRIORITY, task.priority)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        return PendingIntent.getBroadcast(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
