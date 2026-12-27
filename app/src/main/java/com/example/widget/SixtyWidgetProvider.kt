package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.SixtyApp
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.SixtyDatabase
import com.example.data.TaskEntity
import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Glanceable home screen widget displaying today's and overdue priority tasks
 * with one-tap completion checkboxes and a quick-add (+) button.
 */
class SixtyWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_COMPLETE_TASK = "com.example.widget.ACTION_COMPLETE_TASK"
        const val ACTION_WIDGET_REFRESH = "com.example.widget.ACTION_REFRESH"

        private val rowContainerIds = intArrayOf(
            R.id.widget_row_1,
            R.id.widget_row_2,
            R.id.widget_row_3,
            R.id.widget_row_4
        )
        private val rowCheckIds = intArrayOf(
            R.id.widget_check_1,
            R.id.widget_check_2,
            R.id.widget_check_3,
            R.id.widget_check_4
        )
        private val rowTitleIds = intArrayOf(
            R.id.widget_title_1,
            R.id.widget_title_2,
            R.id.widget_title_3,
            R.id.widget_title_4
        )
        private val rowMetaIds = intArrayOf(
            R.id.widget_meta_1,
            R.id.widget_meta_2,
            R.id.widget_meta_3,
            R.id.widget_meta_4
        )
        private val rowDotIds = intArrayOf(
            R.id.widget_dot_1,
            R.id.widget_dot_2,
            R.id.widget_dot_3,
            R.id.widget_dot_4
        )

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SixtyWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, SixtyWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            context.sendBroadcast(intent)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, SixtyWidgetProvider::class.java))
        if (ids.isEmpty()) return

        when (intent.action) {
            ACTION_WIDGET_COMPLETE_TASK -> {
                val taskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID) ?: return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as? SixtyApp
                        val dao = SixtyDatabase.getInstance(context).sixtyDao()
                        val task = dao.getTaskWithSubTasksOnce(taskId)?.task
                        if (app != null && task != null && !task.isCompleted) {
                            app.repository.markTaskCompleted(task)
                        }
                        updateWidgets(context, manager, ids)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_WIDGET_REFRESH -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateWidgets(context, manager, ids)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val today = DateUtils.todayKey()
        val activeTasks = SixtyDatabase.getInstance(context).sixtyDao().getActiveTasksOnce()
        val prioritized = selectWidgetTasks(activeTasks, today)
        val dueTodayOrOverdueCount = activeTasks.count { !it.dueDate.isNullOrBlank() && it.dueDate <= today }

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_sixty_tasks)

            // Header subtitle
            val subtitle = when {
                activeTasks.isEmpty() -> "All clear"
                dueTodayOrOverdueCount > 0 -> "$dueTodayOrOverdueCount due today"
                else -> "${activeTasks.size} active"
            }
            views.setTextViewText(R.id.widget_subtitle, subtitle)

            // Header tap opens Home
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                widgetId * 10 + 1,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header_area, openAppPending)

            // Quick add (+) button deep-links straight into Quick Add sheet
            val addIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ReminderScheduler.EXTRA_OPEN_QUICK_ADD, true)
            }
            val addPending = PendingIntent.getActivity(
                context,
                widgetId * 10 + 2,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_add_button, addPending)

            if (prioritized.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_empty_text, View.GONE)
            }

            for (i in rowContainerIds.indices) {
                val task = prioritized.getOrNull(i)
                if (task == null) {
                    views.setViewVisibility(rowContainerIds[i], View.GONE)
                } else {
                    views.setViewVisibility(rowContainerIds[i], View.VISIBLE)
                    views.setTextViewText(rowTitleIds[i], task.title)

                    val metaParts = buildList {
                        when {
                            task.dueDate == today -> add("Today")
                            !task.dueDate.isNullOrBlank() && task.dueDate < today -> add("Overdue")
                            !task.dueDate.isNullOrBlank() -> add(DateUtils.formatFriendlyDate(task.dueDate))
                        }
                        if (!task.dueTime.isNullOrBlank()) {
                            add(DateUtils.formatFriendlyTime(task.dueTime))
                        }
                    }
                    val meta = metaParts.joinToString(" · ").ifEmpty {
                        if (task.priorityEnum == Priority.NONE) "" else task.priorityEnum.label
                    }
                    views.setTextViewText(rowMetaIds[i], meta)

                    val dotRes = when (task.priorityEnum) {
                        Priority.RED -> R.drawable.widget_dot_red
                        Priority.AMBER -> R.drawable.widget_dot_amber
                        Priority.GREEN -> R.drawable.widget_dot_green
                        Priority.NONE -> null
                    }
                    if (dotRes != null) {
                        views.setViewVisibility(rowDotIds[i], View.VISIBLE)
                        views.setImageViewResource(rowDotIds[i], dotRes)
                    } else {
                        views.setViewVisibility(rowDotIds[i], View.GONE)
                    }

                    val rowIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(ReminderScheduler.EXTRA_TASK_ID, task.id)
                    }
                    val rowPending = PendingIntent.getActivity(
                        context,
                        task.id.hashCode() and 0x7FFFFFFF,
                        rowIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(rowContainerIds[i], rowPending)

                    val checkIntent = Intent(context, SixtyWidgetProvider::class.java).apply {
                        action = ACTION_WIDGET_COMPLETE_TASK
                        putExtra(ReminderScheduler.EXTRA_TASK_ID, task.id)
                    }
                    val checkPending = PendingIntent.getBroadcast(
                        context,
                        (task.id.hashCode() * 31) and 0x7FFFFFFF,
                        checkIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(rowCheckIds[i], checkPending)
                }
            }

            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun selectWidgetTasks(tasks: List<TaskEntity>, today: String): List<TaskEntity> {
        return tasks.sortedWith(
            compareBy<TaskEntity>(
                {
                    when {
                        !it.dueDate.isNullOrBlank() && it.dueDate < today -> 0
                        it.dueDate == today -> 1
                        !it.dueDate.isNullOrBlank() -> 2
                        else -> 3
                    }
                },
                { it.dueDate ?: "9999-99-99" },
                { it.dueTime ?: "99:99" },
                { it.priorityEnum.sortRank },
                { it.sortOrder }
            )
        ).take(4)
    }
}
