package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.DateUtils
import com.example.data.SixtyDatabase
import com.example.reminders.ReminderScheduler
import com.example.ui.components.GratitudeConstellationEngine
import com.example.ui.components.GratitudeSkyMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Standalone home screen widget showcasing the user's live all-time Gratitude Galaxy,
 * star count with galaxy tier, and consecutive-day journaling streak.
 */
class GratitudeWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_GRATITUDE_REFRESH = "com.example.widget.ACTION_GRATITUDE_REFRESH"

        fun formatSubtitle(starCount: Int, tierLabel: String): String {
            return if (starCount <= 0) {
                "Light your first star"
            } else {
                "$tierLabel · $starCount ${if (starCount == 1) "star" else "stars"}"
            }
        }

        fun formatStreakLabel(streakDays: Int): String = "${streakDays}d streak"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, GratitudeWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, GratitudeWidgetProvider::class.java).apply {
                action = ACTION_GRATITUDE_REFRESH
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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_GRATITUDE_REFRESH) return
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, GratitudeWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, manager, ids)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val entries = SixtyDatabase.getInstance(context).sixtyDao().getAllJournalEntriesOnce()
        val today = DateUtils.todayKey()
        val currentMonth = DateUtils.yearMonthFromKey(today)
        val layout = GratitudeConstellationEngine.buildLayout(
            entries = entries,
            mode = GratitudeSkyMode.ALL_TIME,
            monthValue = currentMonth.monthValue,
            daysInMonth = currentMonth.lengthOfMonth()
        )
        val streakDays = GratitudeConstellationEngine.computeStreakDays(entries, today)
        val subtitle = formatSubtitle(layout.stars.size, layout.galaxyTierLabel)
        val density = context.resources.displayMetrics.density

        for (widgetId in appWidgetIds) {
            val options = manager.getAppWidgetOptions(widgetId)
            val widthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)?.takeIf { it > 0 } ?: 320
            val heightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160)?.takeIf { it > 0 } ?: 160
            val renderScale = density.coerceIn(1f, 2f)
            val bitmap = GratitudeGalaxyBitmapRenderer.render(
                layout = layout,
                widthPx = (widthDp * renderScale).toInt(),
                heightPx = (heightDp * renderScale).toInt(),
                density = renderScale
            )

            val views = RemoteViews(context.packageName, R.layout.widget_gratitude_galaxy)
            views.setImageViewBitmap(R.id.widget_galaxy_image, bitmap)
            views.setTextViewText(R.id.widget_galaxy_subtitle, subtitle)

            if (streakDays > 0) {
                views.setViewVisibility(R.id.widget_galaxy_streak_pill, View.VISIBLE)
                views.setTextViewText(R.id.widget_galaxy_streak_pill, formatStreakLabel(streakDays))
            } else {
                views.setViewVisibility(R.id.widget_galaxy_streak_pill, View.GONE)
            }

            val openJournalIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ReminderScheduler.EXTRA_OPEN_JOURNAL, true)
            }
            val openPending = PendingIntent.getActivity(
                context,
                widgetId * 10 + 7,
                openJournalIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_galaxy_root, openPending)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
