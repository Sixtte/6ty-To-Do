package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferences
import com.example.data.BackupManager
import com.example.data.BackupPayload
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.JournalEntryEntity
import com.example.data.JournalMood
import com.example.data.PreferencesStore
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.SixtyDao
import com.example.data.SixtyDatabase
import com.example.data.SixtyRepository
import com.example.data.SubTaskEntity
import com.example.data.SwipeAction
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SixtyDatabaseAndRepoTest {

    private lateinit var db: SixtyDatabase
    private lateinit var dao: SixtyDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SixtyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.sixtyDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun freshInstall_startsBlankWithZeroCategoriesAndTasks() = runTest {
        assertTrue(dao.observeCategories().first().isEmpty())
        assertTrue(dao.observeActiveTasksWithSubTasks().first().isEmpty())
        assertTrue(dao.observeCompletedTasksWithSubTasks().first().isEmpty())
    }

    @Test
    fun categoryAndTaskCrud_reorderAndCompleteFlow() = runTest {
        val now = DateUtils.nowIsoUtc()
        val catWork = CategoryEntity("c1", "Work", 0.0, now)
        val catHome = CategoryEntity("c2", "Personal", 1.0, now)
        dao.insertCategories(listOf(catWork, catHome))

        val t1 = TaskEntity("t1", "c1", "Draft brief", priority = Priority.RED.dbValue, sortOrder = 0.0, createdAt = now)
        val t2 = TaskEntity("t2", "c1", "Send invoice", priority = Priority.AMBER.dbValue, sortOrder = 1.0, createdAt = now)
        dao.insertTasks(listOf(t1, t2))

        // Reorder within category
        dao.updateTasks(listOf(t2.copy(sortOrder = 0.0), t1.copy(sortOrder = 1.0)))
        val reordered = dao.observeActiveTasksWithSubTasks().first()
        assertEquals(listOf("t2", "t1"), reordered.map { it.task.id })

        // Move t1 across category to Personal
        dao.updateTask(t1.copy(categoryId = "c2", sortOrder = 0.0))
        assertEquals("c2", dao.getTaskWithSubTasksOnce("t1")?.task?.categoryId)

        // Complete t2 and verify it leaves active and enters completed
        dao.updateTask(t2.copy(isCompleted = true, completedAt = now))
        assertEquals(listOf("t1"), dao.observeActiveTasksWithSubTasks().first().map { it.task.id })
        assertEquals(listOf("t2"), dao.observeCompletedTasksWithSubTasks().first().map { it.task.id })

        // Restore t2
        dao.updateTask(t2.copy(isCompleted = false, completedAt = null))
        assertEquals(2, dao.observeActiveTasksWithSubTasks().first().size)
        assertTrue(dao.observeCompletedTasksWithSubTasks().first().isEmpty())
    }

    @Test
    fun deleteCategory_moveTasksVsDeleteTasks() = runTest {
        val now = DateUtils.nowIsoUtc()
        dao.insertCategories(
            listOf(
                CategoryEntity("c1", "Source", 0.0, now),
                CategoryEntity("c2", "Target", 1.0, now),
                CategoryEntity("c3", "Disposable", 2.0, now)
            )
        )
        dao.insertTasks(
            listOf(
                TaskEntity("t1", "c1", "Keep me", createdAt = now),
                TaskEntity("t2", "c3", "Delete me", createdAt = now)
            )
        )

        // Move tasks before deleting c1
        dao.deleteCategoryAndMoveTasks("c1", "c2")
        assertEquals("c2", dao.getTaskWithSubTasksOnce("t1")?.task?.categoryId)
        assertTrue(dao.getCategoriesOnce().none { it.id == "c1" })

        // Delete tasks along with c3
        dao.deleteCategoryAndTasks("c3")
        assertNull(dao.getTaskWithSubTasksOnce("t2"))
        assertTrue(dao.getCategoriesOnce().none { it.id == "c3" })
    }

    @Test
    fun subTasks_cascadeDeleteWhenParentDeleted() = runTest {
        val now = DateUtils.nowIsoUtc()
        dao.insertCategory(CategoryEntity("c1", "Errands", 0.0, now))
        dao.insertTask(TaskEntity("t1", "c1", "Grocery run", createdAt = now))
        dao.insertSubTasks(
            listOf(
                SubTaskEntity("s1", "t1", "Milk", isCompleted = false, sortOrder = 0.0),
                SubTaskEntity("s2", "t1", "Bread", isCompleted = true, sortOrder = 1.0)
            )
        )

        val loaded = dao.getTaskWithSubTasksOnce("t1")
        assertNotNull(loaded)
        assertEquals(2, loaded!!.orderedSubTasks.size)

        // Completing parent preserves individual subtask states
        dao.updateTask(loaded.task.copy(isCompleted = true, completedAt = now))
        val completed = dao.getTaskWithSubTasksOnce("t1")
        assertTrue(completed!!.orderedSubTasks.first { it.id == "s2" }.isCompleted)
        assertEquals(false, completed.orderedSubTasks.first { it.id == "s1" }.isCompleted)

        // Deleting parent cascades to subtasks
        dao.deleteTaskById("t1")
        assertTrue(dao.getSubTasksForTaskOnce("t1").isEmpty())
    }

    @Test
    fun backupJson_roundTripIncludesThemeModeAndReplacesDbCleanly() = runTest {
        val now = DateUtils.nowIsoUtc()
        val payload = BackupPayload(
            version = 1,
            exportedAt = now,
            categories = listOf(CategoryEntity("c1", "Deep Work", 0.0, now)),
            tasks = listOf(
                TaskEntity(
                    id = "t1",
                    categoryId = "c1",
                    title = "Ship 6ty v1",
                    description = "Verify dark mode and floating dock",
                    priority = Priority.RED.dbValue,
                    dueDate = "2026-12-21",
                    dueTime = "09:30",
                    reminderOffsetMins = 15,
                    notificationId = 1234,
                    isCompleted = false,
                    sortOrder = 0.0,
                    createdAt = now,
                    completedAt = null
                )
            ),
            subtasks = listOf(SubTaskEntity("s1", "t1", "Run tests", true, 0.0)),
            preferences = AppPreferences(
                defaultPriority = Priority.RED,
                lastUsedCategoryId = "c1",
                defaultReminderOffsetMins = 15,
                onboardingSeen = true,
                themeMode = ThemeMode.DARK,
                swipeLeftAction = SwipeAction.MOVE,
                swipeRightAction = SwipeAction.COMPLETE,
                pushRemindersEnabled = false,
                notificationPromptShown = true
            )
        )

        val defaultPrefs = AppPreferences()
        assertEquals(Priority.NONE, defaultPrefs.defaultPriority)
        assertEquals(false, defaultPrefs.pushRemindersEnabled)
        assertEquals(false, defaultPrefs.notificationPromptShown)
        assertEquals(Priority.NONE.dbValue, TaskEntity("t_def", null, "Default task", createdAt = now).priority)

        val json = BackupManager.encode(payload)
        val decoded = BackupManager.decode(json)

        assertEquals(ThemeMode.DARK, decoded.preferences.themeMode)
        assertEquals(Priority.RED, decoded.preferences.defaultPriority)
        assertEquals(15, decoded.preferences.defaultReminderOffsetMins)
        assertEquals(SwipeAction.MOVE, decoded.preferences.swipeLeftAction)
        assertEquals(SwipeAction.COMPLETE, decoded.preferences.swipeRightAction)
        assertEquals(false, decoded.preferences.pushRemindersEnabled)
        assertEquals(true, decoded.preferences.notificationPromptShown)
        assertEquals("Ship 6ty v1", decoded.tasks.first().title)
        assertEquals("Verify dark mode and floating dock", decoded.tasks.first().description)
        assertEquals("Run tests", decoded.subtasks.first().title)

        // Legacy "none" swipe actions gracefully map back to non-None defaults
        val legacyNoneJson = json
            .replace("\"swipe_left_action\": \"move\"", "\"swipe_left_action\": \"none\"")
            .replace("\"swipe_right_action\": \"complete\"", "\"swipe_right_action\": \"none\"")
        val legacyDecoded = BackupManager.decode(legacyNoneJson)
        assertEquals(SwipeAction.DELETE, legacyDecoded.preferences.swipeLeftAction)
        assertEquals(SwipeAction.MANAGE, legacyDecoded.preferences.swipeRightAction)

        // Replace into DB
        dao.replaceAllData(decoded.categories, decoded.tasks, decoded.subtasks)
        assertEquals(1, dao.getCategoriesOnce().size)
        assertEquals(1, dao.getAllTasksOnce().size)
        assertEquals(1, dao.getAllSubTasksOnce().size)
    }

    @Test
    fun commitOrder_preservesTaskTitlePriorityAndCategoryName() = runTest {
        val now = DateUtils.nowIsoUtc()
        dao.insertCategories(
            listOf(
                CategoryEntity("c1", "Work", 0.0, now),
                CategoryEntity("c2", "Personal", 1.0, now)
            )
        )
        dao.insertTasks(
            listOf(
                TaskEntity(
                    id = "t1",
                    categoryId = "c1",
                    title = "Clicks",
                    description = "Check analytics clicks",
                    priority = Priority.RED.dbValue,
                    dueDate = "2026-12-22",
                    dueTime = "14:30",
                    sortOrder = 0.0,
                    createdAt = now
                ),
                TaskEntity(
                    id = "t2",
                    categoryId = "c2",
                    title = "Existing",
                    priority = Priority.GREEN.dbValue,
                    sortOrder = 0.0,
                    createdAt = now
                )
            )
        )

        // Move "Clicks" between categories and reorder strictly by ID
        dao.commitTaskOrder("c2", listOf("t1", "t2"))

        val moved = dao.getTaskWithSubTasksOnce("t1")?.task
        assertNotNull(moved)
        assertEquals("c2", moved!!.categoryId)
        assertEquals(0.0, moved.sortOrder, 0.001)
        assertEquals("Clicks", moved.title)
        assertEquals("Check analytics clicks", moved.description)
        assertEquals(Priority.RED.dbValue, moved.priority)
        assertEquals("2026-12-22", moved.dueDate)
        assertEquals("14:30", moved.dueTime)

        val existing = dao.getTaskWithSubTasksOnce("t2")?.task
        assertEquals(1.0, existing!!.sortOrder, 0.001)
        assertEquals("Existing", existing.title)
        assertEquals(Priority.GREEN.dbValue, existing.priority)

        // Reorder categories strictly by ID preserves names
        dao.commitCategoryOrder(listOf("c2", "c1"))
        val cats = dao.getCategoriesOnce()
        assertEquals(listOf("c2" to "Personal", "c1" to "Work"), cats.map { it.id to it.name })
    }

    @Test
    fun backupJson_roundTripIncludesCategoryStyleRecurrenceAndBadges() = runTest {
        val now = DateUtils.nowIsoUtc()
        val payload = BackupPayload(
            version = 2,
            exportedAt = now,
            categories = listOf(CategoryEntity("c1", "Fitness", 0.0, now, colorHex = "#1BB89A", iconName = "fitness")),
            tasks = listOf(
                TaskEntity(
                    id = "t1",
                    categoryId = "c1",
                    title = "Morning run",
                    priority = Priority.AMBER.dbValue,
                    dueDate = "2026-12-22",
                    dueTime = "07:00",
                    recurrence = RecurrenceRule.WEEKDAYS.dbValue,
                    createdAt = now
                )
            ),
            subtasks = emptyList(),
            preferences = AppPreferences(showPriorityBadges = true)
        )

        val decoded = BackupManager.decode(BackupManager.encode(payload))
        assertEquals(2, decoded.version)
        assertEquals("#1BB89A", decoded.categories.first().colorHex)
        assertEquals("fitness", decoded.categories.first().iconName)
        assertEquals(RecurrenceRule.WEEKDAYS, decoded.tasks.first().recurrenceEnum)
        assertTrue(decoded.preferences.showPriorityBadges)
    }

    @Test
    fun repository_recurringCompletionSpawnsNextAndUndoRemovesIt() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SixtyRepository(
            dao = dao,
            prefsStore = PreferencesStore(context),
            reminderScheduler = ReminderScheduler(context)
        )
        val cat = repo.createCategory("Daily", colorHex = "#1E6FFF", iconName = "star")
        val task = repo.createTask(
            title = "Standup",
            categoryId = cat.id,
            priority = Priority.AMBER,
            dueDate = "2026-12-22",
            dueTime = "09:30",
            recurrence = RecurrenceRule.DAILY
        )

        val spawnedId = repo.markTaskCompleted(task)
        assertNotNull(spawnedId)

        val activeAfter = dao.observeActiveTasksWithSubTasks().first()
        assertEquals(1, activeAfter.size)
        val next = activeAfter.first().task
        assertEquals(spawnedId, next.id)
        assertEquals("Standup", next.title)
        assertEquals("2026-12-23", next.dueDate)
        assertEquals(RecurrenceRule.DAILY, next.recurrenceEnum)

        // Undo exact restores original and deletes spawned occurrence
        repo.restoreTaskExact(task, spawnedId)
        val activeRestored = dao.observeActiveTasksWithSubTasks().first()
        assertEquals(listOf(task.id), activeRestored.map { it.task.id })
    }

    @Test
    fun rescheduleOverdueAndClearOlderCompleted_workCleanly() = runTest {
        val today = DateUtils.todayKey()
        val oldDue = DateUtils.plusDaysKey(today, -3)
        val now = DateUtils.nowIsoUtc()
        dao.insertTasks(
            listOf(
                TaskEntity("t_old", null, "Overdue", dueDate = oldDue, createdAt = now),
                TaskEntity("t_future", null, "Future", dueDate = DateUtils.plusDaysKey(today, 2), createdAt = now),
                TaskEntity("t_done_old", null, "Old Done", isCompleted = true, completedAt = "2026-01-01T10:00:00.000Z", createdAt = now),
                TaskEntity("t_done_now", null, "Recent Done", isCompleted = true, completedAt = now, createdAt = now)
            )
        )

        val moved = dao.rescheduleOverdueTasks(today)
        assertEquals(1, moved)
        assertEquals(today, dao.getTaskWithSubTasksOnce("t_old")?.task?.dueDate)
        assertEquals(DateUtils.plusDaysKey(today, 2), dao.getTaskWithSubTasksOnce("t_future")?.task?.dueDate)

        val deleted = dao.clearCompletedTasksBefore(DateUtils.plusDaysKey(today, -7))
        assertEquals(1, deleted)
        val remainingCompleted = dao.observeCompletedTasksWithSubTasks().first()
        assertEquals(listOf("t_done_now"), remainingCompleted.map { it.task.id })
    }

    @Test
    fun journal_defaultsOn_crudAndBackupRoundTrip() = runTest {
        val defaults = AppPreferences()
        assertEquals(true, defaults.journalEnabled)
        assertEquals(true, defaults.journalPromptShown)
        assertEquals(false, defaults.journalReminderEnabled)
        assertEquals("20:00", defaults.journalReminderTime)

        val now = DateUtils.nowIsoUtc()
        val entry = JournalEntryEntity(
            dateKey = "2026-12-28",
            itemOne = "Warm coffee",
            itemTwo = "Sunny walk with family",
            updatedAt = now,
            mood = JournalMood.COZY.dbValue
        )
        dao.upsertJournalEntry(entry)
        assertEquals(1, dao.observeAllJournalEntries().first().size)

        // Update same date overwrites in place and preserves mood
        dao.upsertJournalEntry(entry.copy(itemTwo = "Quiet evening reading", mood = JournalMood.CALM.dbValue))
        val updated = dao.observeAllJournalEntries().first()
        assertEquals(1, updated.size)
        assertEquals("Quiet evening reading", updated.first().itemTwo)
        assertEquals(JournalMood.CALM, updated.first().moodEnum)

        // Backup round-trip includes journal entries, mood, and preferences
        val payload = BackupPayload(
            version = 4,
            exportedAt = now,
            categories = emptyList(),
            tasks = emptyList(),
            subtasks = emptyList(),
            journalEntries = updated,
            preferences = AppPreferences(
                journalEnabled = true,
                journalPromptShown = true,
                journalReminderEnabled = true,
                journalReminderTime = "21:15"
            )
        )
        val json = BackupManager.encode(payload)
        val decoded = BackupManager.decode(json)
        assertEquals(4, decoded.version)
        assertEquals(true, decoded.preferences.journalEnabled)
        assertEquals(true, decoded.preferences.journalPromptShown)
        assertEquals(true, decoded.preferences.journalReminderEnabled)
        assertEquals("21:15", decoded.preferences.journalReminderTime)
        assertEquals(1, decoded.journalEntries.size)
        assertEquals("Warm coffee", decoded.journalEntries.first().itemOne)
        assertEquals(JournalMood.CALM, decoded.journalEntries.first().moodEnum)

        // Legacy backup without journal_entries decodes cleanly with journal still enabled
        val legacyJson = """{"version":2,"exported_at":"$now","categories":[],"tasks":[],"subtasks":[],"preferences":{}}"""
        val legacyDecoded = BackupManager.decode(legacyJson)
        assertTrue(legacyDecoded.journalEntries.isEmpty())
        assertEquals(true, legacyDecoded.preferences.journalEnabled)
        assertEquals(false, legacyDecoded.preferences.journalReminderEnabled)
        assertEquals("20:00", legacyDecoded.preferences.journalReminderTime)

        // Replace into DB & delete by date
        dao.replaceAllData(emptyList(), emptyList(), emptyList(), decoded.journalEntries)
        assertEquals(1, dao.getAllJournalEntriesOnce().size)
        dao.deleteJournalEntryByDate("2026-12-28")
        assertTrue(dao.getAllJournalEntriesOnce().isEmpty())
    }
}
