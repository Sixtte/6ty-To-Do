package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sixtyDataStore: DataStore<Preferences> by preferencesDataStore(name = "sixty_preferences")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val DEFAULT_PRIORITY = stringPreferencesKey("default_priority")
        val LAST_USED_CATEGORY_ID = stringPreferencesKey("last_used_category_id")
        val DEFAULT_REMINDER_OFFSET_MINS = intPreferencesKey("default_reminder_offset_mins")
        val HAS_DEFAULT_REMINDER = booleanPreferencesKey("has_default_reminder")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val SHOW_PRIORITY_BADGES = booleanPreferencesKey("show_priority_badges")
        val PUSH_REMINDERS_ENABLED = booleanPreferencesKey("push_reminders_enabled")
        val NOTIFICATION_PROMPT_SHOWN = booleanPreferencesKey("notification_prompt_shown")
        val JOURNAL_ENABLED = booleanPreferencesKey("journal_enabled")
        val JOURNAL_PROMPT_SHOWN = booleanPreferencesKey("journal_prompt_shown")
        val JOURNAL_REMINDER_ENABLED = booleanPreferencesKey("journal_reminder_enabled")
        val JOURNAL_REMINDER_TIME = stringPreferencesKey("journal_reminder_time")
        val TASK_VIEW_LAYOUT = stringPreferencesKey("task_view_layout")
        val TASK_GROUPING = stringPreferencesKey("task_grouping")
        val TASK_SORT_ORDER = stringPreferencesKey("task_sort_order")
        val TASK_DUE_FILTER = stringPreferencesKey("task_due_filter")
        val GCAL_SYNC_ENABLED = booleanPreferencesKey("gcal_sync_enabled")
        val GCAL_ACCOUNT_EMAIL = stringPreferencesKey("gcal_account_email")
        val GCAL_LAST_SYNCED_AT = stringPreferencesKey("gcal_last_synced_at")
        // Legacy keys read for graceful upgrade
        val LEGACY_TASK_SWIPE_LEFT = stringPreferencesKey("task_swipe_left")
        val LEGACY_TASK_SWIPE_RIGHT = stringPreferencesKey("task_swipe_right")
        val LEGACY_CATEGORY_SWIPE_LEFT = stringPreferencesKey("category_swipe_left")
        val LEGACY_CATEGORY_SWIPE_RIGHT = stringPreferencesKey("category_swipe_right")
    }

    val preferences: Flow<AppPreferences> = context.sixtyDataStore.data.map { prefs ->
        val defaultReminder = if (prefs[Keys.HAS_DEFAULT_REMINDER] == true) {
            prefs[Keys.DEFAULT_REMINDER_OFFSET_MINS]
        } else {
            null
        }
        AppPreferences(
            defaultPriority = Priority.fromDb(prefs[Keys.DEFAULT_PRIORITY]),
            lastUsedCategoryId = prefs[Keys.LAST_USED_CATEGORY_ID],
            defaultReminderOffsetMins = defaultReminder,
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false,
            themeMode = ThemeMode.fromDb(prefs[Keys.THEME_MODE]),
            swipeLeftAction = SwipeAction.fromDb(
                prefs[Keys.SWIPE_LEFT_ACTION]
                    ?: prefs[Keys.LEGACY_TASK_SWIPE_LEFT]
                    ?: prefs[Keys.LEGACY_CATEGORY_SWIPE_LEFT],
                fallback = SwipeAction.DELETE
            ).takeIf { it != SwipeAction.NONE } ?: SwipeAction.DELETE,
            swipeRightAction = SwipeAction.fromDb(
                prefs[Keys.SWIPE_RIGHT_ACTION]
                    ?: prefs[Keys.LEGACY_TASK_SWIPE_RIGHT]
                    ?: prefs[Keys.LEGACY_CATEGORY_SWIPE_RIGHT],
                fallback = SwipeAction.MANAGE
            ).takeIf { it != SwipeAction.NONE } ?: SwipeAction.MANAGE,
            showPriorityBadges = prefs[Keys.SHOW_PRIORITY_BADGES] ?: true,
            pushRemindersEnabled = prefs[Keys.PUSH_REMINDERS_ENABLED] ?: false,
            notificationPromptShown = prefs[Keys.NOTIFICATION_PROMPT_SHOWN] ?: false,
            journalEnabled = prefs[Keys.JOURNAL_ENABLED] ?: false,
            journalPromptShown = prefs[Keys.JOURNAL_PROMPT_SHOWN] ?: false,
            journalReminderEnabled = prefs[Keys.JOURNAL_REMINDER_ENABLED] ?: false,
            journalReminderTime = prefs[Keys.JOURNAL_REMINDER_TIME] ?: "20:00",
            taskViewLayout = TaskViewLayout.fromDb(prefs[Keys.TASK_VIEW_LAYOUT]),
            taskGrouping = TaskGrouping.fromDb(prefs[Keys.TASK_GROUPING]),
            taskSortOrder = TaskSortOrder.fromDb(prefs[Keys.TASK_SORT_ORDER]),
            taskDueFilter = TaskDueFilter.fromDb(prefs[Keys.TASK_DUE_FILTER]),
            gcalSyncEnabled = prefs[Keys.GCAL_SYNC_ENABLED] ?: false,
            gcalAccountEmail = prefs[Keys.GCAL_ACCOUNT_EMAIL],
            gcalLastSyncedAt = prefs[Keys.GCAL_LAST_SYNCED_AT]
        )
    }

    suspend fun getOnce(): AppPreferences = preferences.first()

    suspend fun setDefaultPriority(priority: Priority) {
        context.sixtyDataStore.edit { it[Keys.DEFAULT_PRIORITY] = priority.dbValue }
    }

    suspend fun setLastUsedCategoryId(categoryId: String?) {
        context.sixtyDataStore.edit {
            if (categoryId == null) it.remove(Keys.LAST_USED_CATEGORY_ID)
            else it[Keys.LAST_USED_CATEGORY_ID] = categoryId
        }
    }

    suspend fun setDefaultReminderOffset(minutes: Int?) {
        context.sixtyDataStore.edit {
            if (minutes == null) {
                it[Keys.HAS_DEFAULT_REMINDER] = false
                it.remove(Keys.DEFAULT_REMINDER_OFFSET_MINS)
            } else {
                it[Keys.HAS_DEFAULT_REMINDER] = true
                it[Keys.DEFAULT_REMINDER_OFFSET_MINS] = minutes
            }
        }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.sixtyDataStore.edit { it[Keys.ONBOARDING_SEEN] = seen }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sixtyDataStore.edit { it[Keys.THEME_MODE] = mode.dbValue }
    }

    suspend fun setSwipeLeftAction(action: SwipeAction) {
        context.sixtyDataStore.edit { it[Keys.SWIPE_LEFT_ACTION] = action.dbValue }
    }

    suspend fun setSwipeRightAction(action: SwipeAction) {
        context.sixtyDataStore.edit { it[Keys.SWIPE_RIGHT_ACTION] = action.dbValue }
    }

    suspend fun setShowPriorityBadges(enabled: Boolean) {
        context.sixtyDataStore.edit { it[Keys.SHOW_PRIORITY_BADGES] = enabled }
    }

    suspend fun setPushRemindersEnabled(enabled: Boolean) {
        context.sixtyDataStore.edit { it[Keys.PUSH_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setNotificationPromptShown(shown: Boolean) {
        context.sixtyDataStore.edit { it[Keys.NOTIFICATION_PROMPT_SHOWN] = shown }
    }

    suspend fun setJournalEnabled(enabled: Boolean) {
        context.sixtyDataStore.edit { it[Keys.JOURNAL_ENABLED] = enabled }
    }

    suspend fun setJournalPromptShown(shown: Boolean) {
        context.sixtyDataStore.edit { it[Keys.JOURNAL_PROMPT_SHOWN] = shown }
    }

    suspend fun setJournalReminderEnabled(enabled: Boolean) {
        context.sixtyDataStore.edit { it[Keys.JOURNAL_REMINDER_ENABLED] = enabled }
    }

    suspend fun setJournalReminderTime(timeKey: String) {
        context.sixtyDataStore.edit { it[Keys.JOURNAL_REMINDER_TIME] = timeKey }
    }

    suspend fun setTaskViewLayout(layout: TaskViewLayout) {
        context.sixtyDataStore.edit { it[Keys.TASK_VIEW_LAYOUT] = layout.dbValue }
    }

    suspend fun setTaskGrouping(grouping: TaskGrouping) {
        context.sixtyDataStore.edit { it[Keys.TASK_GROUPING] = grouping.dbValue }
    }

    suspend fun setTaskSortOrder(sortOrder: TaskSortOrder) {
        context.sixtyDataStore.edit { it[Keys.TASK_SORT_ORDER] = sortOrder.dbValue }
    }

    suspend fun setTaskDueFilter(filter: TaskDueFilter) {
        context.sixtyDataStore.edit { it[Keys.TASK_DUE_FILTER] = filter.dbValue }
    }

    suspend fun resetDisplaySettings() {
        context.sixtyDataStore.edit {
            it[Keys.TASK_VIEW_LAYOUT] = TaskViewLayout.BOARD.dbValue
            it[Keys.TASK_GROUPING] = TaskGrouping.CATEGORY.dbValue
            it[Keys.TASK_SORT_ORDER] = TaskSortOrder.MANUAL.dbValue
            it[Keys.TASK_DUE_FILTER] = TaskDueFilter.ALL.dbValue
        }
    }

    suspend fun setGCalConnection(enabled: Boolean, email: String?) {
        context.sixtyDataStore.edit {
            it[Keys.GCAL_SYNC_ENABLED] = enabled
            if (email.isNullOrBlank()) {
                it.remove(Keys.GCAL_ACCOUNT_EMAIL)
            } else {
                it[Keys.GCAL_ACCOUNT_EMAIL] = email.trim()
            }
        }
    }

    suspend fun setGCalSyncEnabled(enabled: Boolean) {
        context.sixtyDataStore.edit { it[Keys.GCAL_SYNC_ENABLED] = enabled }
    }

    suspend fun setGCalLastSyncedAt(isoUtc: String?) {
        context.sixtyDataStore.edit {
            if (isoUtc.isNullOrBlank()) it.remove(Keys.GCAL_LAST_SYNCED_AT)
            else it[Keys.GCAL_LAST_SYNCED_AT] = isoUtc
        }
    }

    suspend fun clearGCalConnection() {
        context.sixtyDataStore.edit {
            it[Keys.GCAL_SYNC_ENABLED] = false
            it.remove(Keys.GCAL_ACCOUNT_EMAIL)
            it.remove(Keys.GCAL_LAST_SYNCED_AT)
        }
    }

    suspend fun applyAll(prefs: AppPreferences) {
        setDefaultPriority(prefs.defaultPriority)
        setLastUsedCategoryId(prefs.lastUsedCategoryId)
        setDefaultReminderOffset(prefs.defaultReminderOffsetMins)
        setOnboardingSeen(prefs.onboardingSeen)
        setThemeMode(prefs.themeMode)
        setSwipeLeftAction(prefs.swipeLeftAction.takeIf { it != SwipeAction.NONE } ?: SwipeAction.DELETE)
        setSwipeRightAction(prefs.swipeRightAction.takeIf { it != SwipeAction.NONE } ?: SwipeAction.MANAGE)
        setShowPriorityBadges(prefs.showPriorityBadges)
        setPushRemindersEnabled(prefs.pushRemindersEnabled)
        setNotificationPromptShown(prefs.notificationPromptShown)
        setJournalEnabled(prefs.journalEnabled)
        setJournalPromptShown(prefs.journalPromptShown)
        setJournalReminderEnabled(prefs.journalReminderEnabled)
        setJournalReminderTime(prefs.journalReminderTime)
        setTaskViewLayout(prefs.taskViewLayout)
        setTaskGrouping(prefs.taskGrouping)
        setTaskSortOrder(prefs.taskSortOrder)
        setTaskDueFilter(prefs.taskDueFilter)
    }
}
