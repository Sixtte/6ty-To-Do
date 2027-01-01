package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SixtyDao {
    // Categories
    @Query("SELECT * FROM categories ORDER BY sort_order ASC, created_at ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sort_order ASC, created_at ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT MAX(sort_order) FROM categories")
    suspend fun getMaxCategorySortOrder(): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Update
    suspend fun updateCategories(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET sort_order = :sortOrder WHERE id = :categoryId")
    suspend fun updateCategorySortOrder(categoryId: String, sortOrder: Double)

    @Transaction
    suspend fun commitCategoryOrder(orderedCategoryIds: List<String>) {
        orderedCategoryIds.forEachIndexed { idx, categoryId ->
            updateCategorySortOrder(categoryId, idx.toDouble())
        }
    }

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    // Tasks
    @Transaction
    @Query("SELECT * FROM tasks WHERE is_completed = 0 ORDER BY sort_order ASC, created_at ASC")
    fun observeActiveTasksWithSubTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE is_completed = 1 ORDER BY completed_at DESC, created_at DESC")
    fun observeCompletedTasksWithSubTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskWithSubTasks(taskId: String): Flow<TaskWithSubTasks?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskWithSubTasksOnce(taskId: String): TaskWithSubTasks?

    @Query("SELECT * FROM tasks ORDER BY sort_order ASC, created_at ASC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE is_completed = 0 ORDER BY due_date ASC, due_time ASC, sort_order ASC")
    suspend fun getActiveTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE is_completed = 0 AND due_date IS NOT NULL AND due_time IS NOT NULL AND reminder_offset_mins IS NOT NULL")
    suspend fun getTasksWithRemindersOnce(): List<TaskEntity>

    @Query("SELECT MAX(sort_order) FROM tasks WHERE is_completed = 0 AND ((:categoryId IS NULL AND category_id IS NULL) OR category_id = :categoryId)")
    suspend fun getMaxTaskSortOrder(categoryId: String?): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Update
    suspend fun updateTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: String)

    @Query("DELETE FROM tasks WHERE category_id = :categoryId AND is_completed = 0")
    suspend fun deleteActiveTasksByCategory(categoryId: String)

    @Query("UPDATE tasks SET category_id = :categoryId, sort_order = :sortOrder WHERE id = :taskId")
    suspend fun updateTaskCategoryAndOrder(taskId: String, categoryId: String?, sortOrder: Double)

    @Transaction
    suspend fun commitTaskOrder(categoryId: String?, orderedTaskIds: List<String>) {
        orderedTaskIds.forEachIndexed { idx, taskId ->
            updateTaskCategoryAndOrder(taskId, categoryId, idx.toDouble())
        }
    }

    @Query("UPDATE tasks SET category_id = :targetCategoryId WHERE category_id = :sourceCategoryId")
    suspend fun moveAllTasksToCategory(sourceCategoryId: String, targetCategoryId: String?)

    @Query("UPDATE tasks SET due_date = :todayKey WHERE is_completed = 0 AND due_date IS NOT NULL AND due_date < :todayKey")
    suspend fun rescheduleOverdueTasks(todayKey: String): Int

    @Query("DELETE FROM tasks WHERE is_completed = 1")
    suspend fun clearAllCompletedTasks()

    @Query("DELETE FROM tasks WHERE is_completed = 1 AND (completed_at IS NULL OR substr(completed_at, 1, 10) < :cutoffDateKey)")
    suspend fun clearCompletedTasksBefore(cutoffDateKey: String): Int

    // Sub-tasks
    @Query("SELECT * FROM subtasks ORDER BY sort_order ASC")
    suspend fun getAllSubTasksOnce(): List<SubTaskEntity>

    @Query("SELECT * FROM subtasks WHERE task_id = :taskId ORDER BY sort_order ASC")
    suspend fun getSubTasksForTaskOnce(taskId: String): List<SubTaskEntity>

    @Query("SELECT MAX(sort_order) FROM subtasks WHERE task_id = :taskId")
    suspend fun getMaxSubTaskSortOrder(taskId: String): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTask(subTask: SubTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTasks(subTasks: List<SubTaskEntity>)

    @Update
    suspend fun updateSubTask(subTask: SubTaskEntity)

    @Update
    suspend fun updateSubTasks(subTasks: List<SubTaskEntity>)

    @Query("DELETE FROM subtasks WHERE id = :id")
    suspend fun deleteSubTaskById(id: String)

    // Journal entries
    @Query("SELECT * FROM journal_entries ORDER BY date_key DESC")
    fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY date_key DESC")
    suspend fun getAllJournalEntriesOnce(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(entries: List<JournalEntryEntity>)

    @Query("DELETE FROM journal_entries WHERE date_key = :dateKey")
    suspend fun deleteJournalEntryByDate(dateKey: String)

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllJournalEntries()

    // Full import replacement
    @Query("DELETE FROM subtasks")
    suspend fun deleteAllSubTasks()

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Transaction
    suspend fun replaceAllData(
        categories: List<CategoryEntity>,
        tasks: List<TaskEntity>,
        subtasks: List<SubTaskEntity>,
        journalEntries: List<JournalEntryEntity> = emptyList()
    ) {
        deleteAllSubTasks()
        deleteAllTasks()
        deleteAllCategories()
        deleteAllJournalEntries()
        insertCategories(categories)
        insertTasks(tasks)
        insertSubTasks(subtasks)
        if (journalEntries.isNotEmpty()) {
            insertJournalEntries(journalEntries)
        }
    }

    @Transaction
    suspend fun deleteCategoryAndMoveTasks(categoryId: String, moveToCategoryId: String?) {
        moveAllTasksToCategory(categoryId, moveToCategoryId)
        deleteCategoryById(categoryId)
    }

    @Transaction
    suspend fun deleteCategoryAndTasks(categoryId: String) {
        deleteActiveTasksByCategory(categoryId)
        deleteCategoryById(categoryId)
    }

    // Google Calendar sync helpers
    @Query("SELECT * FROM tasks WHERE gcal_sync_state IN ('pending_upsert', 'pending_delete') ORDER BY is_completed ASC, due_date ASC, sort_order ASC")
    suspend fun getTasksPendingCalendarSyncOnce(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE gcal_sync_state IN ('pending_upsert', 'pending_delete')")
    fun observePendingCalendarTaskCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM gcal_pending_deletions")
    fun observePendingCalendarDeletionCount(): Flow<Int>

    @Query("UPDATE tasks SET google_calendar_event_id = :eventId, gcal_sync_state = :syncState WHERE id = :taskId")
    suspend fun updateTaskCalendarSync(taskId: String, eventId: String?, syncState: String)

    @Query("UPDATE tasks SET gcal_sync_state = 'pending_upsert' WHERE is_completed = 0 AND due_date IS NOT NULL AND gcal_sync_state != 'pending_delete'")
    suspend fun markAllDatedActiveTasksPendingSync()

    @Query("UPDATE tasks SET gcal_sync_state = 'pending_upsert' WHERE is_completed = 0 AND due_date = :todayKey AND gcal_sync_state != 'pending_delete'")
    suspend fun markTasksDueOnDatePendingSync(todayKey: String)

    @Query("UPDATE tasks SET google_calendar_event_id = NULL, gcal_sync_state = 'none'")
    suspend fun clearAllTaskCalendarLinks()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingCalendarDeletion(entry: PendingCalendarDeletionEntity)

    @Query("SELECT * FROM gcal_pending_deletions ORDER BY created_at ASC")
    suspend fun getPendingCalendarDeletionsOnce(): List<PendingCalendarDeletionEntity>

    @Query("DELETE FROM gcal_pending_deletions WHERE event_id = :eventId")
    suspend fun deletePendingCalendarDeletion(eventId: String)

    @Query("DELETE FROM gcal_pending_deletions")
    suspend fun clearPendingCalendarDeletions()

    // Read-only external Google Calendar events (Fixed blocks)
    @Query("SELECT * FROM external_calendar_events ORDER BY date_key ASC, start_time ASC, title ASC")
    fun observeExternalCalendarEvents(): Flow<List<ExternalCalendarEventEntity>>

    @Query("SELECT * FROM external_calendar_events ORDER BY date_key ASC, start_time ASC, title ASC")
    suspend fun getExternalCalendarEventsOnce(): List<ExternalCalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExternalCalendarEvents(events: List<ExternalCalendarEventEntity>)

    @Query("DELETE FROM external_calendar_events")
    suspend fun clearExternalCalendarEvents()

    @Transaction
    suspend fun replaceExternalCalendarEvents(events: List<ExternalCalendarEventEntity>) {
        clearExternalCalendarEvents()
        if (events.isNotEmpty()) {
            insertExternalCalendarEvents(events)
        }
    }
}
