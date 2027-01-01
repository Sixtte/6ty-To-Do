package com.example.data

import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class SixtyRepository(
    private val dao: SixtyDao,
    private val prefsStore: PreferencesStore,
    private val reminderScheduler: ReminderScheduler,
    private val onTasksChanged: () -> Unit = {},
    private val onCalendarDataChanged: () -> Unit = {},
    private val onJournalChanged: () -> Unit = {}
) {
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val activeTasks: Flow<List<TaskWithSubTasks>> = dao.observeActiveTasksWithSubTasks()
    val completedTasks: Flow<List<TaskWithSubTasks>> = dao.observeCompletedTasksWithSubTasks()
    val journalEntries: Flow<List<JournalEntryEntity>> = dao.observeAllJournalEntries()
    val externalCalendarEvents: Flow<List<ExternalCalendarEventEntity>> = dao.observeExternalCalendarEvents()
    val preferences: Flow<AppPreferences> = prefsStore.preferences

    fun observeTask(taskId: String): Flow<TaskWithSubTasks?> = dao.observeTaskWithSubTasks(taskId)

    fun observePendingCalendarCount(): Flow<Int> = combine(
        dao.observePendingCalendarTaskCount(),
        dao.observePendingCalendarDeletionCount()
    ) { taskCount, deletionCount -> taskCount + deletionCount }

    suspend fun createCategory(
        name: String,
        colorHex: String? = null,
        iconName: String? = null
    ): CategoryEntity {
        val trimmed = name.trim()
        val maxSort = dao.getMaxCategorySortOrder() ?: -1.0
        val category = CategoryEntity(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            sortOrder = maxSort + 1.0,
            createdAt = DateUtils.nowIsoUtc(),
            colorHex = colorHex,
            iconName = iconName
        )
        dao.insertCategory(category)
        prefsStore.setLastUsedCategoryId(category.id)
        return category
    }

    suspend fun renameCategory(category: CategoryEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        dao.updateCategory(category.copy(name = trimmed))
    }

    suspend fun updateCategoryStyle(
        category: CategoryEntity,
        newName: String? = null,
        colorHex: String?,
        iconName: String?
    ) {
        val name = newName?.trim()?.takeIf { it.isNotEmpty() } ?: category.name
        dao.updateCategory(
            category.copy(
                name = name,
                colorHex = colorHex,
                iconName = iconName
            )
        )
    }

    suspend fun reorderCategories(orderedCategories: List<CategoryEntity>) {
        dao.commitCategoryOrder(orderedCategories.map { it.id })
    }

    suspend fun deleteCategoryMoveTasks(categoryId: String, targetCategoryId: String?) {
        dao.deleteCategoryAndMoveTasks(categoryId, targetCategoryId)
        val prefs = prefsStore.getOnce()
        if (prefs.lastUsedCategoryId == categoryId) {
            prefsStore.setLastUsedCategoryId(targetCategoryId)
        }
        onTasksChanged()
    }

    suspend fun deleteCategoryWithTasks(categoryId: String) {
        val prefs = prefsStore.getOnce()
        val now = DateUtils.nowIsoUtc()
        val allTasks = dao.getAllTasksOnce()
        var queuedCalendarDelete = false
        allTasks.filter { it.categoryId == categoryId && !it.isCompleted }.forEach { task ->
            reminderScheduler.cancelForTask(task.id, task.notificationId)
            val eventId = task.googleCalendarEventId
            if (prefs.isGCalConnected && !eventId.isNullOrBlank()) {
                dao.insertPendingCalendarDeletion(PendingCalendarDeletionEntity(eventId, now))
                queuedCalendarDelete = true
            }
        }
        dao.deleteCategoryAndTasks(categoryId)
        if (prefs.lastUsedCategoryId == categoryId) {
            prefsStore.setLastUsedCategoryId(null)
        }
        onTasksChanged()
        if (queuedCalendarDelete) onCalendarDataChanged()
    }

    suspend fun createTask(
        title: String,
        categoryId: String?,
        priority: Priority,
        description: String? = null,
        dueDate: String? = null,
        dueTime: String? = null,
        reminderOffsetMins: Int? = null,
        subTaskTitles: List<String> = emptyList(),
        recurrence: RecurrenceRule = RecurrenceRule.NONE,
        recurrenceEndDate: String? = null,
        durationMinutes: Int = 30,
        preferredWindow: PreferredWindow? = null,
        parsedTimeDismissed: Boolean = false
    ): TaskEntity {
        val id = UUID.randomUUID().toString()
        val maxSort = dao.getMaxTaskSortOrder(categoryId) ?: -1.0
        val effectiveDate = dueDate ?: if (recurrence != RecurrenceRule.NONE) DateUtils.todayKey() else null
        val effectiveEndDate = if (recurrence != RecurrenceRule.NONE && effectiveDate != null) {
            recurrenceEndDate?.takeIf { it.isNotBlank() && it >= effectiveDate }
        } else null
        val anchorDay = if (recurrence == RecurrenceRule.MONTHLY) {
            DateUtils.dayOfMonthFromKey(effectiveDate)
        } else null
        val effectiveReminder = if (effectiveDate != null && dueTime != null) reminderOffsetMins else null
        val notifId = if (effectiveReminder != null) ReminderScheduler.notificationIdForTask(id) else null
        val cleanDesc = normalizeDescriptionPreservingLines(description)
        val cleanDuration = durationMinutes.coerceIn(5, 720)
        val cleanWindow = preferredWindow?.takeIf { it != PreferredWindow.ANY }?.dbValue

        val prefs = prefsStore.getOnce()
        val shouldSyncGCal = effectiveDate != null && prefs.isGCalConnected && prefs.gcalSyncEnabled
        val task = TaskEntity(
            id = id,
            categoryId = categoryId,
            title = title.trim(),
            description = cleanDesc,
            priority = priority.dbValue,
            dueDate = effectiveDate,
            dueTime = dueTime,
            reminderOffsetMins = effectiveReminder,
            notificationId = notifId,
            isCompleted = false,
            sortOrder = maxSort + 1.0,
            createdAt = DateUtils.nowIsoUtc(),
            completedAt = null,
            recurrence = recurrence.dbValue,
            recurrenceEndDate = effectiveEndDate,
            recurrenceAnchorDay = anchorDay,
            googleCalendarEventId = null,
            gcalSyncState = if (shouldSyncGCal) GCalSyncState.PENDING_UPSERT.dbValue else GCalSyncState.NONE.dbValue,
            durationMinutes = cleanDuration,
            preferredWindow = cleanWindow,
            parsedTimeDismissed = parsedTimeDismissed
        )
        dao.insertTask(task)

        val validSubs = subTaskTitles.map { it.trim() }.filter { it.isNotEmpty() }
        if (validSubs.isNotEmpty()) {
            dao.insertSubTasks(validSubs.mapIndexed { idx, subTitle ->
                SubTaskEntity(
                    id = UUID.randomUUID().toString(),
                    taskId = id,
                    title = subTitle,
                    isCompleted = false,
                    sortOrder = idx.toDouble()
                )
            })
        }

        prefsStore.setLastUsedCategoryId(categoryId)
        scheduleIfEnabled(task)
        onTasksChanged()
        if (shouldSyncGCal) onCalendarDataChanged()
        return task
    }

    suspend fun updateTask(task: TaskEntity) {
        val previous = dao.getTaskWithSubTasksOnce(task.id)?.task
        val prefs = prefsStore.getOnce()
        val effectiveReminder = if (task.dueDate != null && task.dueTime != null) task.reminderOffsetMins else null
        val notifId = if (effectiveReminder != null) {
            task.notificationId ?: ReminderScheduler.notificationIdForTask(task.id)
        } else {
            null
        }
        val rule = task.recurrenceEnum
        val cleanEndDate = if (rule != RecurrenceRule.NONE && task.dueDate != null) {
            task.recurrenceEndDate?.takeIf { it.isNotBlank() && it >= task.dueDate }
        } else null
        val cleanAnchorDay = if (rule == RecurrenceRule.MONTHLY) {
            task.recurrenceAnchorDay ?: DateUtils.dayOfMonthFromKey(task.dueDate)
        } else null
        val cleanTitle = task.title.trim()
        val cleanDesc = normalizeDescriptionPreservingLines(task.description)
        val cleanDuration = task.durationMinutes.coerceIn(5, 720)
        val existingEventId = previous?.googleCalendarEventId ?: task.googleCalendarEventId

        val calendarFieldChanged = previous == null ||
            previous.title != cleanTitle ||
            previous.description != cleanDesc ||
            previous.dueDate != task.dueDate ||
            previous.dueTime != task.dueTime ||
            previous.safeDurationMinutes != cleanDuration ||
            previous.reminderOffsetMins != effectiveReminder ||
            previous.recurrence != task.recurrence ||
            previous.recurrenceEndDate != cleanEndDate ||
            previous.recurrenceAnchorDay != cleanAnchorDay ||
            previous.isCompleted != task.isCompleted

        val nextSyncState: String = when {
            task.dueDate.isNullOrBlank() && !existingEventId.isNullOrBlank() ->
                GCalSyncState.PENDING_DELETE.dbValue
            task.dueDate.isNullOrBlank() ->
                GCalSyncState.NONE.dbValue
            prefs.isGCalConnected && prefs.gcalSyncEnabled &&
                (calendarFieldChanged || existingEventId.isNullOrBlank() || previous?.gcalSyncStateEnum != GCalSyncState.SYNCED) ->
                GCalSyncState.PENDING_UPSERT.dbValue
            else ->
                previous?.gcalSyncState ?: task.gcalSyncState
        }

        val cleanTask = task.copy(
            title = cleanTitle,
            description = cleanDesc,
            durationMinutes = cleanDuration,
            reminderOffsetMins = effectiveReminder,
            notificationId = notifId,
            recurrenceEndDate = cleanEndDate,
            recurrenceAnchorDay = cleanAnchorDay,
            googleCalendarEventId = existingEventId,
            gcalSyncState = nextSyncState
        )
        dao.updateTask(cleanTask)
        if (cleanTask.isCompleted || effectiveReminder == null) {
            reminderScheduler.cancelForTask(cleanTask.id, task.notificationId)
        } else {
            rescheduleSoonestIfEnabled()
        }
        onTasksChanged()
        if (nextSyncState == GCalSyncState.PENDING_UPSERT.dbValue || nextSyncState == GCalSyncState.PENDING_DELETE.dbValue) {
            onCalendarDataChanged()
        }
    }

    /**
     * Marks a task completed and, if it has a recurrence rule, automatically spawns its next
     * active occurrence (copying subtasks reset to incomplete). Returns the spawned task ID if any.
     */
    suspend fun markTaskCompleted(task: TaskEntity): String? {
        val latest = dao.getTaskWithSubTasksOnce(task.id)?.task ?: task
        val prefs = prefsStore.getOnce()
        val syncActive = prefs.isGCalConnected && prefs.gcalSyncEnabled
        reminderScheduler.cancelForTask(latest.id, latest.notificationId)

        val shouldUpdateCompletedEvent = !latest.dueDate.isNullOrBlank() &&
            (syncActive || !latest.googleCalendarEventId.isNullOrBlank())
        val completedSyncState = if (shouldUpdateCompletedEvent) {
            GCalSyncState.PENDING_UPSERT.dbValue
        } else {
            latest.gcalSyncState
        }
        dao.updateTask(
            latest.copy(
                isCompleted = true,
                completedAt = DateUtils.nowIsoUtc(),
                gcalSyncState = completedSyncState
            )
        )

        var spawnedTaskId: String? = null
        val rule = latest.recurrenceEnum
        if (rule != RecurrenceRule.NONE) {
            val anchorDay = latest.recurrenceAnchorDay ?: DateUtils.dayOfMonthFromKey(latest.dueDate)
            val nextDate = DateUtils.nextOccurrenceDateKey(
                baseDateKey = latest.dueDate,
                rule = rule,
                anchorDayOfMonth = anchorDay,
                endDateKey = latest.recurrenceEndDate
            )
            if (nextDate != null) {
                val existingSubs = dao.getSubTasksForTaskOnce(latest.id)
                val nextId = UUID.randomUUID().toString()
                val effectiveReminder = if (latest.dueTime != null) latest.reminderOffsetMins else null
                val nextNotifId = if (effectiveReminder != null) ReminderScheduler.notificationIdForTask(nextId) else null
                val maxSort = dao.getMaxTaskSortOrder(latest.categoryId) ?: -1.0

                val nextTask = latest.copy(
                    id = nextId,
                    dueDate = nextDate,
                    reminderOffsetMins = effectiveReminder,
                    notificationId = nextNotifId,
                    isCompleted = false,
                    sortOrder = maxSort + 1.0,
                    createdAt = DateUtils.nowIsoUtc(),
                    completedAt = null,
                    recurrenceEndDate = latest.recurrenceEndDate,
                    recurrenceAnchorDay = anchorDay,
                    googleCalendarEventId = null,
                    gcalSyncState = if (syncActive) GCalSyncState.PENDING_UPSERT.dbValue else GCalSyncState.NONE.dbValue
                )
                dao.insertTask(nextTask)
                if (existingSubs.isNotEmpty()) {
                    dao.insertSubTasks(existingSubs.mapIndexed { idx, sub ->
                        SubTaskEntity(
                            id = UUID.randomUUID().toString(),
                            taskId = nextId,
                            title = sub.title,
                            isCompleted = false,
                            sortOrder = idx.toDouble()
                        )
                    })
                }
                scheduleIfEnabled(nextTask)
                spawnedTaskId = nextId
            }
        }

        onTasksChanged()
        if (shouldUpdateCompletedEvent || (syncActive && spawnedTaskId != null)) {
            onCalendarDataChanged()
        }
        return spawnedTaskId
    }

    suspend fun restoreTask(task: TaskEntity) {
        val latest = dao.getTaskWithSubTasksOnce(task.id)?.task ?: task
        val prefs = prefsStore.getOnce()
        val categories = dao.getCategoriesOnce()
        val validCatId = latest.categoryId?.takeIf { id -> categories.any { it.id == id } }
        val shouldSync = !latest.dueDate.isNullOrBlank() &&
            ((prefs.isGCalConnected && prefs.gcalSyncEnabled) || !latest.googleCalendarEventId.isNullOrBlank())
        val restored = latest.copy(
            categoryId = validCatId,
            isCompleted = false,
            completedAt = null,
            gcalSyncState = if (shouldSync) GCalSyncState.PENDING_UPSERT.dbValue else latest.gcalSyncState
        )
        dao.updateTask(restored)
        scheduleIfEnabled(restored)
        onTasksChanged()
        if (shouldSync) onCalendarDataChanged()
    }

    suspend fun restoreTaskExact(previousTask: TaskEntity, deleteSpawnedTaskId: String? = null) {
        val prefs = prefsStore.getOnce()
        val existingPrev = dao.getTaskWithSubTasksOnce(previousTask.id)?.task
        var triggerSync = false
        if (deleteSpawnedTaskId != null) {
            dao.getTaskWithSubTasksOnce(deleteSpawnedTaskId)?.task?.let { spawned ->
                reminderScheduler.cancelForTask(spawned.id, spawned.notificationId)
                val spawnedEventId = spawned.googleCalendarEventId
                if (prefs.isGCalConnected && !spawnedEventId.isNullOrBlank()) {
                    dao.insertPendingCalendarDeletion(
                        PendingCalendarDeletionEntity(spawnedEventId, DateUtils.nowIsoUtc())
                    )
                    triggerSync = true
                }
            }
            dao.deleteTaskById(deleteSpawnedTaskId)
        }
        val eventId = existingPrev?.googleCalendarEventId ?: previousTask.googleCalendarEventId
        val shouldSync = !previousTask.dueDate.isNullOrBlank() &&
            ((prefs.isGCalConnected && prefs.gcalSyncEnabled) || !eventId.isNullOrBlank())
        val restored = previousTask.copy(
            isCompleted = false,
            completedAt = null,
            googleCalendarEventId = eventId,
            gcalSyncState = if (shouldSync) GCalSyncState.PENDING_UPSERT.dbValue else (existingPrev?.gcalSyncState ?: previousTask.gcalSyncState)
        )
        dao.updateTask(restored)
        scheduleIfEnabled(restored)
        onTasksChanged()
        if (shouldSync || triggerSync) onCalendarDataChanged()
    }

    suspend fun deleteTask(task: TaskEntity) {
        val latest = dao.getTaskWithSubTasksOnce(task.id)?.task ?: task
        val prefs = prefsStore.getOnce()
        val eventId = latest.googleCalendarEventId
        var triggerSync = false
        if (prefs.isGCalConnected && !eventId.isNullOrBlank()) {
            dao.insertPendingCalendarDeletion(PendingCalendarDeletionEntity(eventId, DateUtils.nowIsoUtc()))
            triggerSync = true
        }
        reminderScheduler.cancelForTask(latest.id, latest.notificationId)
        dao.deleteTaskById(latest.id)
        onTasksChanged()
        if (triggerSync) onCalendarDataChanged()
    }

    suspend fun restoreDeletedTask(snapshot: TaskWithSubTasks) {
        val prefs = prefsStore.getOnce()
        val eventId = snapshot.task.googleCalendarEventId
        if (!eventId.isNullOrBlank()) {
            dao.deletePendingCalendarDeletion(eventId)
        }
        val shouldSync = !snapshot.task.dueDate.isNullOrBlank() &&
            prefs.isGCalConnected && prefs.gcalSyncEnabled
        val taskToInsert = if (shouldSync) {
            snapshot.task.copy(gcalSyncState = GCalSyncState.PENDING_UPSERT.dbValue)
        } else {
            snapshot.task
        }
        dao.insertTask(taskToInsert)
        if (snapshot.subTasks.isNotEmpty()) {
            dao.insertSubTasks(snapshot.subTasks)
        }
        if (!taskToInsert.isCompleted) {
            scheduleIfEnabled(taskToInsert)
        }
        onTasksChanged()
        if (shouldSync) onCalendarDataChanged()
    }

    suspend fun rescheduleAllOverdueToToday(todayKey: String = DateUtils.todayKey()): Int {
        val moved = dao.rescheduleOverdueTasks(todayKey)
        if (moved > 0) {
            val prefs = prefsStore.getOnce()
            if (prefs.isGCalConnected && prefs.gcalSyncEnabled) {
                dao.markTasksDueOnDatePendingSync(todayKey)
                onCalendarDataChanged()
            }
            rescheduleSoonestIfEnabled()
            onTasksChanged()
        }
        return moved
    }

    suspend fun clearAllCompleted() {
        dao.clearAllCompletedTasks()
        onTasksChanged()
    }

    suspend fun clearCompletedOlderThanDays(days: Int = 7): Int {
        val cutoff = DateUtils.plusDaysKey(DateUtils.todayKey(), -days)
        val count = dao.clearCompletedTasksBefore(cutoff)
        if (count > 0) onTasksChanged()
        return count
    }

    suspend fun commitTaskOrderInCategory(categoryId: String?, orderedTasks: List<TaskEntity>) {
        dao.commitTaskOrder(categoryId, orderedTasks.map { it.id })
        onTasksChanged()
    }

    suspend fun moveTaskToCategory(task: TaskEntity, targetCategoryId: String?, insertAtStart: Boolean = false) {
        val allActive = dao.getAllTasksOnce()
            .filter { !it.isCompleted && it.categoryId == targetCategoryId && it.id != task.id }
            .sortedBy { it.sortOrder }
        val newOrderIds = if (insertAtStart) {
            listOf(task.id) + allActive.map { it.id }
        } else {
            allActive.map { it.id } + task.id
        }
        dao.commitTaskOrder(targetCategoryId, newOrderIds)
        onTasksChanged()
    }

    // Sub-tasks
    suspend fun addSubTask(taskId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val maxSort = dao.getMaxSubTaskSortOrder(taskId) ?: -1.0
        dao.insertSubTask(
            SubTaskEntity(
                id = UUID.randomUUID().toString(),
                taskId = taskId,
                title = trimmed,
                isCompleted = false,
                sortOrder = maxSort + 1.0
            )
        )
    }

    suspend fun toggleSubTask(subTask: SubTaskEntity) {
        dao.updateSubTask(subTask.copy(isCompleted = !subTask.isCompleted))
    }

    suspend fun renameSubTask(subTask: SubTaskEntity, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        dao.updateSubTask(subTask.copy(title = trimmed))
    }

    suspend fun deleteSubTask(subTaskId: String) {
        dao.deleteSubTaskById(subTaskId)
    }

    suspend fun reorderSubTasks(ordered: List<SubTaskEntity>) {
        dao.updateSubTasks(ordered.mapIndexed { idx, sub -> sub.copy(sortOrder = idx.toDouble()) })
    }

    // Preferences
    suspend fun setDefaultPriority(priority: Priority) = prefsStore.setDefaultPriority(priority)
    suspend fun setDefaultReminderOffset(minutes: Int?) = prefsStore.setDefaultReminderOffset(minutes)
    suspend fun setOnboardingSeen(seen: Boolean) = prefsStore.setOnboardingSeen(seen)
    suspend fun setThemeMode(mode: ThemeMode) = prefsStore.setThemeMode(mode)
    suspend fun setSwipeLeftAction(action: SwipeAction) = prefsStore.setSwipeLeftAction(action)
    suspend fun setSwipeRightAction(action: SwipeAction) = prefsStore.setSwipeRightAction(action)
    suspend fun setShowPriorityBadges(enabled: Boolean) = prefsStore.setShowPriorityBadges(enabled)
    suspend fun setPushRemindersEnabled(enabled: Boolean) {
        prefsStore.setPushRemindersEnabled(enabled)
        if (enabled) {
            reminderScheduler.rescheduleSoonest(dao)
        } else {
            cancelAllScheduledReminders()
        }
    }
    suspend fun setNotificationPromptShown(shown: Boolean) = prefsStore.setNotificationPromptShown(shown)
    suspend fun setTaskViewLayout(layout: TaskViewLayout) = prefsStore.setTaskViewLayout(layout)
    suspend fun setTaskGrouping(grouping: TaskGrouping) = prefsStore.setTaskGrouping(grouping)
    suspend fun setTaskSortOrder(sortOrder: TaskSortOrder) = prefsStore.setTaskSortOrder(sortOrder)
    suspend fun setTaskDueFilter(filter: TaskDueFilter) = prefsStore.setTaskDueFilter(filter)
    suspend fun resetDisplaySettings() = prefsStore.resetDisplaySettings()

    // Gratitude Journal
    suspend fun saveJournalEntry(dateKey: String, itemOne: String, itemTwo: String, mood: String? = null) {
        val cleanOne = itemOne.trim()
        val cleanTwo = itemTwo.trim()
        if (cleanOne.isEmpty() && cleanTwo.isEmpty()) {
            dao.deleteJournalEntryByDate(dateKey)
            onJournalChanged()
            return
        }
        dao.upsertJournalEntry(
            JournalEntryEntity(
                dateKey = dateKey,
                itemOne = cleanOne,
                itemTwo = cleanTwo,
                updatedAt = DateUtils.nowIsoUtc(),
                mood = JournalMood.fromDb(mood)?.dbValue
            )
        )
        onJournalChanged()
    }

    suspend fun deleteJournalEntry(dateKey: String) {
        dao.deleteJournalEntryByDate(dateKey)
        onJournalChanged()
    }

    suspend fun setJournalEnabled(enabled: Boolean) {
        prefsStore.setJournalEnabled(enabled)
        if (!enabled) {
            reminderScheduler.cancelDailyJournalReminder()
        } else {
            val prefs = prefsStore.getOnce()
            if (prefs.journalReminderEnabled) {
                reminderScheduler.scheduleDailyJournalReminder(prefs.journalReminderTime)
            }
        }
    }

    suspend fun setJournalPromptShown(shown: Boolean) = prefsStore.setJournalPromptShown(shown)

    suspend fun setJournalReminderEnabled(enabled: Boolean) {
        prefsStore.setJournalReminderEnabled(enabled)
        val prefs = prefsStore.getOnce()
        if (enabled) {
            reminderScheduler.scheduleDailyJournalReminder(prefs.journalReminderTime)
        } else {
            reminderScheduler.cancelDailyJournalReminder()
        }
    }

    suspend fun setJournalReminderTime(timeKey: String) {
        prefsStore.setJournalReminderTime(timeKey)
        val prefs = prefsStore.getOnce()
        if (prefs.journalReminderEnabled) {
            reminderScheduler.scheduleDailyJournalReminder(timeKey)
        }
    }

    // Google Calendar integration helpers
    suspend fun connectGoogleCalendar(accountEmail: String) {
        prefsStore.setGCalConnection(email = accountEmail.trim(), enabled = true)
        dao.markAllDatedActiveTasksPendingSync()
    }

    suspend fun setGCalSyncEnabled(enabled: Boolean) {
        prefsStore.setGCalSyncEnabled(enabled)
        if (enabled) {
            dao.markAllDatedActiveTasksPendingSync()
            onCalendarDataChanged()
        }
    }

    suspend fun disconnectGoogleCalendar() {
        dao.clearPendingCalendarDeletions()
        dao.clearAllTaskCalendarLinks()
        dao.clearExternalCalendarEvents()
        prefsStore.clearGCalConnection()
    }

    // Backup / Restore
    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            version = 7,
            exportedAt = DateUtils.nowIsoUtc(),
            categories = dao.getCategoriesOnce(),
            tasks = dao.getAllTasksOnce(),
            subtasks = dao.getAllSubTasksOnce(),
            journalEntries = dao.getAllJournalEntriesOnce(),
            preferences = prefsStore.getOnce()
        )
        return BackupManager.encode(payload)
    }

    suspend fun importBackupJson(json: String): Result<Int> = runCatching {
        val payload = BackupManager.decode(json)
        cancelAllScheduledReminders()
        reminderScheduler.cancelDailyJournalReminder()
        dao.replaceAllData(
            payload.categories,
            payload.tasks,
            payload.subtasks,
            payload.journalEntries
        )
        prefsStore.applyAll(payload.preferences)
        rescheduleSoonestIfEnabled()
        rescheduleJournalReminderIfEnabled()
        onTasksChanged()
        onJournalChanged()
        payload.tasks.size
    }

    suspend fun rescheduleAllReminders() {
        rescheduleSoonestIfEnabled()
        rescheduleJournalReminderIfEnabled()
    }

    private suspend fun rescheduleJournalReminderIfEnabled() {
        val prefs = prefsStore.getOnce()
        if (prefs.journalReminderEnabled) {
            reminderScheduler.scheduleDailyJournalReminder(prefs.journalReminderTime)
        } else {
            reminderScheduler.cancelDailyJournalReminder()
        }
    }

    private suspend fun scheduleIfEnabled(task: TaskEntity) {
        if (prefsStore.getOnce().pushRemindersEnabled) {
            reminderScheduler.scheduleForTask(task)
        } else {
            reminderScheduler.cancelForTask(task.id, task.notificationId)
        }
    }

    private suspend fun rescheduleSoonestIfEnabled() {
        if (prefsStore.getOnce().pushRemindersEnabled) {
            reminderScheduler.rescheduleSoonest(dao)
        } else {
            cancelAllScheduledReminders()
        }
    }

    private suspend fun cancelAllScheduledReminders() {
        dao.getTasksWithRemindersOnce().forEach {
            reminderScheduler.cancelForTask(it.id, it.notificationId)
        }
    }

    companion object {
        /**
         * Preserves intentional multi-line formatting, blank lines, and indentation while
         * normalizing CRLF/CR line endings and guarding against empty or literal null/undefined.
         */
        fun normalizeDescriptionPreservingLines(raw: String?): String? {
            if (raw == null) return null
            val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
            val trimmedCheck = normalized.trim()
            if (trimmedCheck.isEmpty()) return null
            if (trimmedCheck.equals("null", ignoreCase = true) ||
                trimmedCheck.equals("undefined", ignoreCase = true)
            ) {
                return null
            }
            return normalized.trimEnd()
        }
    }
}
