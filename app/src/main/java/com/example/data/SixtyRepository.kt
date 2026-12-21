package com.example.data

import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SixtyRepository(
    private val dao: SixtyDao,
    private val prefsStore: PreferencesStore,
    private val reminderScheduler: ReminderScheduler
) {
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val activeTasks: Flow<List<TaskWithSubTasks>> = dao.observeActiveTasksWithSubTasks()
    val completedTasks: Flow<List<TaskWithSubTasks>> = dao.observeCompletedTasksWithSubTasks()
    val preferences: Flow<AppPreferences> = prefsStore.preferences

    fun observeTask(taskId: String): Flow<TaskWithSubTasks?> = dao.observeTaskWithSubTasks(taskId)

    suspend fun createCategory(name: String): CategoryEntity {
        val trimmed = name.trim()
        val maxSort = dao.getMaxCategorySortOrder() ?: -1.0
        val category = CategoryEntity(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            sortOrder = maxSort + 1.0,
            createdAt = DateUtils.nowIsoUtc()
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

    suspend fun reorderCategories(orderedCategories: List<CategoryEntity>) {
        val updated = orderedCategories.mapIndexed { idx, cat ->
            cat.copy(sortOrder = idx.toDouble())
        }
        dao.updateCategories(updated)
    }

    suspend fun deleteCategoryMoveTasks(categoryId: String, targetCategoryId: String?) {
        dao.deleteCategoryAndMoveTasks(categoryId, targetCategoryId)
        val prefs = prefsStore.getOnce()
        if (prefs.lastUsedCategoryId == categoryId) {
            prefsStore.setLastUsedCategoryId(targetCategoryId)
        }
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
    }

    suspend fun createTask(
        title: String,
        categoryId: String?,
        priority: Priority,
        description: String? = null,
        dueDate: String? = null,
        dueTime: String? = null,
        reminderOffsetMins: Int? = null,
        subTaskTitles: List<String> = emptyList()
    ): TaskEntity {
        val id = UUID.randomUUID().toString()
        val maxSort = dao.getMaxTaskSortOrder(categoryId) ?: -1.0
        val effectiveReminder = if (dueDate != null && dueTime != null) reminderOffsetMins else null
        val notifId = if (effectiveReminder != null) ReminderScheduler.notificationIdForTask(id) else null

        val task = TaskEntity(
            id = id,
            categoryId = categoryId,
            title = title.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            priority = priority.dbValue,
            dueDate = dueDate,
            dueTime = dueTime,
            reminderOffsetMins = effectiveReminder,
            notificationId = notifId,
            isCompleted = false,
            sortOrder = maxSort + 1.0,
            createdAt = DateUtils.nowIsoUtc(),
            completedAt = null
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
        reminderScheduler.scheduleForTask(task)
        return task
    }

    suspend fun updateTask(task: TaskEntity) {
        val effectiveReminder = if (task.dueDate != null && task.dueTime != null) task.reminderOffsetMins else null
        val notifId = if (effectiveReminder != null) {
            task.notificationId ?: ReminderScheduler.notificationIdForTask(task.id)
        } else {
            null
        }
        val cleanTask = task.copy(
            title = task.title.trim(),
            description = task.description?.trim()?.takeIf { it.isNotEmpty() },
            reminderOffsetMins = effectiveReminder,
            notificationId = notifId
        )
        dao.updateTask(cleanTask)
        if (cleanTask.isCompleted || effectiveReminder == null) {
            reminderScheduler.cancelForTask(cleanTask.id, task.notificationId)
        } else {
            reminderScheduler.rescheduleSoonest(dao)
        }
    }

    suspend fun markTaskCompleted(task: TaskEntity) {
        reminderScheduler.cancelForTask(task.id, task.notificationId)
        dao.updateTask(
            task.copy(
                isCompleted = true,
                completedAt = DateUtils.nowIsoUtc()
            )
        )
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
        reminderScheduler.scheduleForTask(restored)
    }

    suspend fun restoreTaskExact(previousTask: TaskEntity) {
        val restored = previousTask.copy(isCompleted = false, completedAt = null)
        dao.updateTask(restored)
        reminderScheduler.scheduleForTask(restored)
    }

    suspend fun deleteTask(task: TaskEntity) {
        reminderScheduler.cancelForTask(task.id, task.notificationId)
        dao.deleteTaskById(task.id)
    }

    suspend fun restoreDeletedTask(snapshot: TaskWithSubTasks) {
        dao.insertTask(snapshot.task)
        if (snapshot.subTasks.isNotEmpty()) {
            dao.insertSubTasks(snapshot.subTasks)
        }
        if (!snapshot.task.isCompleted) {
            reminderScheduler.scheduleForTask(snapshot.task)
        }
    }

    suspend fun clearAllCompleted() {
        dao.clearAllCompletedTasks()
    }

    suspend fun commitTaskOrderInCategory(categoryId: String?, orderedTasks: List<TaskEntity>) {
        val updated = orderedTasks.mapIndexed { idx, task ->
            task.copy(categoryId = categoryId, sortOrder = idx.toDouble())
        }
        dao.updateTasks(updated)
    }

    suspend fun moveTaskToCategory(task: TaskEntity, targetCategoryId: String?, insertAtStart: Boolean = false) {
        val allActive = dao.getAllTasksOnce().filter { !it.isCompleted && it.categoryId == targetCategoryId && it.id != task.id }
            .sortedBy { it.sortOrder }
        val newList = if (insertAtStart) listOf(task) + allActive else allActive + task
        commitTaskOrderInCategory(targetCategoryId, newList)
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

    // Backup / Restore
    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            version = 1,
            exportedAt = DateUtils.nowIsoUtc(),
            categories = dao.getCategoriesOnce(),
            tasks = dao.getAllTasksOnce(),
            subtasks = dao.getAllSubTasksOnce(),
            preferences = prefsStore.getOnce()
        )
        return BackupManager.encode(payload)
    }

    suspend fun importBackupJson(json: String): Result<Int> = runCatching {
        val payload = BackupManager.decode(json)
        // Cancel existing reminders first
        dao.getTasksWithRemindersOnce().forEach {
            reminderScheduler.cancelForTask(it.id, it.notificationId)
        }
        dao.replaceAllData(payload.categories, payload.tasks, payload.subtasks)
        prefsStore.applyAll(payload.preferences)
        reminderScheduler.rescheduleSoonest(dao)
        payload.tasks.size
    }

    suspend fun rescheduleAllReminders() {
        reminderScheduler.rescheduleSoonest(dao)
    }
}
