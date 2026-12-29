package com.example.data

import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SixtyRepository(
    private val dao: SixtyDao,
    private val prefsStore: PreferencesStore,
    private val reminderScheduler: ReminderScheduler,
    private val onTasksChanged: () -> Unit = {}
) {
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val activeTasks: Flow<List<TaskWithSubTasks>> = dao.observeActiveTasksWithSubTasks()
    val completedTasks: Flow<List<TaskWithSubTasks>> = dao.observeCompletedTasksWithSubTasks()
    val journalEntries: Flow<List<JournalEntryEntity>> = dao.observeAllJournalEntries()
    val preferences: Flow<AppPreferences> = prefsStore.preferences

    fun observeTask(taskId: String): Flow<TaskWithSubTasks?> = dao.observeTaskWithSubTasks(taskId)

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
        val allTasks = dao.getAllTasksOnce()
        allTasks.filter { it.categoryId == categoryId && !it.isCompleted }.forEach { task ->
            reminderScheduler.cancelForTask(task.id, task.notificationId)
        }
        dao.deleteCategoryAndTasks(categoryId)
        val prefs = prefsStore.getOnce()
        if (prefs.lastUsedCategoryId == categoryId) {
            prefsStore.setLastUsedCategoryId(null)
        }
        onTasksChanged()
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
        recurrenceEndDate: String? = null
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

        val task = TaskEntity(
            id = id,
            categoryId = categoryId,
            title = title.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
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
            recurrenceAnchorDay = anchorDay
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
        return task
    }

    suspend fun updateTask(task: TaskEntity) {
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
        val cleanTask = task.copy(
            title = task.title.trim(),
            description = task.description?.trim()?.takeIf { it.isNotEmpty() },
            reminderOffsetMins = effectiveReminder,
            notificationId = notifId,
            recurrenceEndDate = cleanEndDate,
            recurrenceAnchorDay = cleanAnchorDay
        )
        dao.updateTask(cleanTask)
        if (cleanTask.isCompleted || effectiveReminder == null) {
            reminderScheduler.cancelForTask(cleanTask.id, task.notificationId)
        } else {
            rescheduleSoonestIfEnabled()
        }
        onTasksChanged()
    }

    /**
     * Marks a task completed and, if it has a recurrence rule, automatically spawns its next
     * active occurrence (copying subtasks reset to incomplete). Returns the spawned task ID if any.
     */
    suspend fun markTaskCompleted(task: TaskEntity): String? {
        reminderScheduler.cancelForTask(task.id, task.notificationId)
        dao.updateTask(
            task.copy(
                isCompleted = true,
                completedAt = DateUtils.nowIsoUtc()
            )
        )

        var spawnedTaskId: String? = null
        val rule = task.recurrenceEnum
        if (rule != RecurrenceRule.NONE) {
            val anchorDay = task.recurrenceAnchorDay ?: DateUtils.dayOfMonthFromKey(task.dueDate)
            val nextDate = DateUtils.nextOccurrenceDateKey(
                baseDateKey = task.dueDate,
                rule = rule,
                anchorDayOfMonth = anchorDay,
                endDateKey = task.recurrenceEndDate
            )
            if (nextDate != null) {
                val existingSubs = dao.getSubTasksForTaskOnce(task.id)
                val nextId = UUID.randomUUID().toString()
                val effectiveReminder = if (task.dueTime != null) task.reminderOffsetMins else null
                val nextNotifId = if (effectiveReminder != null) ReminderScheduler.notificationIdForTask(nextId) else null
                val maxSort = dao.getMaxTaskSortOrder(task.categoryId) ?: -1.0

                val nextTask = task.copy(
                    id = nextId,
                    dueDate = nextDate,
                    reminderOffsetMins = effectiveReminder,
                    notificationId = nextNotifId,
                    isCompleted = false,
                    sortOrder = maxSort + 1.0,
                    createdAt = DateUtils.nowIsoUtc(),
                    completedAt = null,
                    recurrenceEndDate = task.recurrenceEndDate,
                    recurrenceAnchorDay = anchorDay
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
        return spawnedTaskId
    }

    suspend fun restoreTask(task: TaskEntity) {
        val categories = dao.getCategoriesOnce()
        val validCatId = task.categoryId?.takeIf { id -> categories.any { it.id == id } }
        val restored = task.copy(
            categoryId = validCatId,
            isCompleted = false,
            completedAt = null
        )
        dao.updateTask(restored)
        scheduleIfEnabled(restored)
        onTasksChanged()
    }

    suspend fun restoreTaskExact(previousTask: TaskEntity, deleteSpawnedTaskId: String? = null) {
        if (deleteSpawnedTaskId != null) {
            dao.getTaskWithSubTasksOnce(deleteSpawnedTaskId)?.task?.let { spawned ->
                reminderScheduler.cancelForTask(spawned.id, spawned.notificationId)
            }
            dao.deleteTaskById(deleteSpawnedTaskId)
        }
        val restored = previousTask.copy(isCompleted = false, completedAt = null)
        dao.updateTask(restored)
        scheduleIfEnabled(restored)
        onTasksChanged()
    }

    suspend fun deleteTask(task: TaskEntity) {
        reminderScheduler.cancelForTask(task.id, task.notificationId)
        dao.deleteTaskById(task.id)
        onTasksChanged()
    }

    suspend fun restoreDeletedTask(snapshot: TaskWithSubTasks) {
        dao.insertTask(snapshot.task)
        if (snapshot.subTasks.isNotEmpty()) {
            dao.insertSubTasks(snapshot.subTasks)
        }
        if (!snapshot.task.isCompleted) {
            scheduleIfEnabled(snapshot.task)
        }
        onTasksChanged()
    }

    suspend fun rescheduleAllOverdueToToday(todayKey: String = DateUtils.todayKey()): Int {
        val moved = dao.rescheduleOverdueTasks(todayKey)
        if (moved > 0) {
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
    }

    suspend fun deleteJournalEntry(dateKey: String) {
        dao.deleteJournalEntryByDate(dateKey)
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
        if (enabled && prefs.journalEnabled) {
            reminderScheduler.scheduleDailyJournalReminder(prefs.journalReminderTime)
        } else {
            reminderScheduler.cancelDailyJournalReminder()
        }
    }

    suspend fun setJournalReminderTime(timeKey: String) {
        prefsStore.setJournalReminderTime(timeKey)
        val prefs = prefsStore.getOnce()
        if (prefs.journalEnabled && prefs.journalReminderEnabled) {
            reminderScheduler.scheduleDailyJournalReminder(timeKey)
        }
    }

    // Backup / Restore
    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            version = 5,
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
        payload.tasks.size
    }

    suspend fun rescheduleAllReminders() {
        rescheduleSoonestIfEnabled()
        rescheduleJournalReminderIfEnabled()
    }

    private suspend fun rescheduleJournalReminderIfEnabled() {
        val prefs = prefsStore.getOnce()
        if (prefs.journalEnabled && prefs.journalReminderEnabled) {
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
}
