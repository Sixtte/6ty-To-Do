package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SixtyApp
import com.example.data.AppPreferences
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.SubTaskEntity
import com.example.data.SwipeAction
import com.example.data.TaskEntity
import com.example.data.TaskWithSubTasks
import com.example.ui.components.UndoBannerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface QuickFilter {
    data object All : QuickFilter
    data class ByPriority(val priority: Priority) : QuickFilter
    data class ByCategory(val categoryId: String) : QuickFilter
}

sealed class PendingUndoAction {
    data class CompleteTask(val task: TaskEntity, val spawnedTaskId: String? = null) : PendingUndoAction()
    data class DeleteTask(val snapshot: TaskWithSubTasks) : PendingUndoAction()
}

data class HomeUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val activeTasks: List<TaskWithSubTasks> = emptyList(),
    val completedTasks: List<TaskWithSubTasks> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val searchQuery: String = "",
    val activeFilter: QuickFilter = QuickFilter.All,
    val pendingCompletedIds: Set<String> = emptySet(),
    val undoBanner: UndoBannerState? = null,
    val isLoaded: Boolean = false
) {
    val upcomingReminders: List<Pair<TaskEntity, Long>>
        get() {
            val now = System.currentTimeMillis()
            return activeTasks
                .map { it.task }
                .filter { !pendingCompletedIds.contains(it.id) }
                .mapNotNull { task ->
                    val trigger = DateUtils.computeReminderTriggerMillis(
                        task.dueDate,
                        task.dueTime,
                        task.reminderOffsetMins
                    )
                    if (trigger != null && trigger > now) task to trigger else null
                }
                .sortedBy { it.second }
        }

    val completedTodayCount: Int
        get() {
            val today = DateUtils.todayKey()
            return completedTasks.count { DateUtils.completedLocalDayKey(it.task.completedAt) == today } +
                pendingCompletedIds.size
        }

    val activeDueTodayCount: Int
        get() {
            val today = DateUtils.todayKey()
            return activeTasks.count {
                !pendingCompletedIds.contains(it.task.id) &&
                    !it.task.dueDate.isNullOrBlank() &&
                    it.task.dueDate <= today
            }
        }

    val totalTodayTarget: Int
        get() = completedTodayCount + activeDueTodayCount

    val dailyProgressFraction: Float
        get() {
            val total = totalTodayTarget
            return if (total <= 0) 0f else (completedTodayCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    val currentStreakDays: Int
        get() {
            val allDates = completedTasks.map { it.task.completedAt }.toMutableList()
            if (pendingCompletedIds.isNotEmpty()) allDates.add(DateUtils.nowIsoUtc())
            return DateUtils.computeStreakDays(allDates)
        }

    val weeklyCompletedCounts: List<Pair<String, Int>>
        get() {
            val allDates = completedTasks.map { it.task.completedAt }.toMutableList()
            repeat(pendingCompletedIds.size) { allDates.add(DateUtils.nowIsoUtc()) }
            return DateUtils.weeklyCompletionSeries(allDates)
        }

    val overdueActiveCount: Int
        get() {
            val today = DateUtils.todayKey()
            return activeTasks.count {
                !pendingCompletedIds.contains(it.task.id) &&
                    !it.task.dueDate.isNullOrBlank() &&
                    it.task.dueDate < today
            }
        }
}

class SixtyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as SixtyApp).repository

    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow<QuickFilter>(QuickFilter.All)
    private val _pendingCompletedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _undoBanner = MutableStateFlow<UndoBannerState?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)

    private var pendingUndo: PendingUndoAction? = null
    private var undoTimerJob: Job? = null

    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.categories,
        repository.activeTasks,
        repository.completedTasks,
        repository.preferences,
        _searchQuery,
        _activeFilter,
        _pendingCompletedIds,
        _undoBanner
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val categories = values[0] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val activeTasks = values[1] as List<TaskWithSubTasks>
        @Suppress("UNCHECKED_CAST")
        val completedTasks = values[2] as List<TaskWithSubTasks>
        val preferences = values[3] as AppPreferences
        val searchQuery = values[4] as String
        val activeFilter = values[5] as QuickFilter
        @Suppress("UNCHECKED_CAST")
        val pendingIds = values[6] as Set<String>
        val undoBanner = values[7] as UndoBannerState?

        val safeFilter = if (activeFilter is QuickFilter.ByCategory &&
            categories.none { it.id == activeFilter.categoryId }
        ) {
            QuickFilter.All
        } else {
            activeFilter
        }

        HomeUiState(
            categories = categories,
            activeTasks = activeTasks,
            completedTasks = completedTasks,
            preferences = preferences,
            searchQuery = searchQuery,
            activeFilter = safeFilter,
            pendingCompletedIds = pendingIds,
            undoBanner = undoBanner,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setActiveFilter(filter: QuickFilter) {
        _activeFilter.value = filter
    }

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    private fun showInfoToast(message: String) {
        _toastMessage.value = message
    }

    fun observeTask(taskId: String) = repository.observeTask(taskId)

    // --- Categories ---
    fun createCategory(
        name: String,
        colorHex: String? = null,
        iconName: String? = null,
        onCreated: ((CategoryEntity) -> Unit)? = null
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val cat = repository.createCategory(trimmed, colorHex, iconName)
            onCreated?.invoke(cat)
        }
    }

    fun renameCategory(category: CategoryEntity, newName: String) {
        viewModelScope.launch { repository.renameCategory(category, newName) }
    }

    fun updateCategoryStyle(
        category: CategoryEntity,
        newName: String? = null,
        colorHex: String?,
        iconName: String?
    ) {
        viewModelScope.launch { repository.updateCategoryStyle(category, newName, colorHex, iconName) }
    }

    fun reorderCategories(ordered: List<CategoryEntity>) {
        viewModelScope.launch { repository.reorderCategories(ordered) }
    }

    fun deleteCategoryMoveTasks(categoryId: String, targetCategoryId: String?) {
        viewModelScope.launch { repository.deleteCategoryMoveTasks(categoryId, targetCategoryId) }
    }

    fun deleteCategoryWithTasks(categoryId: String) {
        viewModelScope.launch { repository.deleteCategoryWithTasks(categoryId) }
    }

    // --- Tasks ---
    fun createTask(
        title: String,
        categoryId: String?,
        priority: Priority,
        description: String? = null,
        dueDate: String? = null,
        dueTime: String? = null,
        reminderOffsetMins: Int? = null,
        subTaskTitles: List<String> = emptyList(),
        recurrence: RecurrenceRule = RecurrenceRule.NONE,
        onCreated: ((TaskEntity) -> Unit)? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val task = repository.createTask(
                title = title,
                categoryId = categoryId,
                priority = priority,
                description = description,
                dueDate = dueDate,
                dueTime = dueTime,
                reminderOffsetMins = reminderOffsetMins,
                subTaskTitles = subTaskTitles,
                recurrence = recurrence
            )
            onCreated?.invoke(task)
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch { repository.updateTask(task) }
    }

    fun cycleTaskPriority(task: TaskEntity) {
        val next = when (task.priorityEnum) {
            Priority.RED -> Priority.AMBER
            Priority.AMBER -> Priority.GREEN
            Priority.GREEN -> Priority.RED
        }
        updateTask(task.copy(priority = next.dbValue))
    }

    fun rescheduleAllOverdueToToday() {
        viewModelScope.launch {
            val moved = repository.rescheduleAllOverdueToToday()
            if (moved > 0) {
                showInfoToast(if (moved == 1) "Moved 1 overdue task to Today" else "Moved $moved overdue tasks to Today")
            }
        }
    }

    fun triggerCompleteTask(task: TaskEntity) {
        if (_pendingCompletedIds.value.contains(task.id)) {
            undoCurrentAction()
            return
        }
        flushPendingUndoNow()

        pendingUndo = PendingUndoAction.CompleteTask(task)
        _pendingCompletedIds.update { it + task.id }
        val repeatNote = if (task.recurrenceEnum != RecurrenceRule.NONE) " · next scheduled" else ""
        _undoBanner.value = UndoBannerState(
            id = UUID.randomUUID().toString(),
            message = "Completed \"${task.title}\"$repeatNote",
            actionLabel = "Undo"
        )

        undoTimerJob = viewModelScope.launch {
            delay(4_500L)
            commitPendingCompletion(task)
        }
    }

    fun triggerDeleteTask(snapshot: TaskWithSubTasks) {
        flushPendingUndoNow()
        pendingUndo = PendingUndoAction.DeleteTask(snapshot)
        viewModelScope.launch {
            repository.deleteTask(snapshot.task)
        }
        _undoBanner.value = UndoBannerState(
            id = UUID.randomUUID().toString(),
            message = "Deleted \"${snapshot.task.title}\"",
            actionLabel = "Undo"
        )
        undoTimerJob = viewModelScope.launch {
            delay(4_500L)
            pendingUndo = null
            _undoBanner.value = null
        }
    }

    fun undoCurrentAction() {
        val action = pendingUndo ?: return
        undoTimerJob?.cancel()
        undoTimerJob = null
        pendingUndo = null
        _undoBanner.value = null

        when (action) {
            is PendingUndoAction.CompleteTask -> {
                _pendingCompletedIds.update { it - action.task.id }
                viewModelScope.launch {
                    repository.restoreTaskExact(action.task, action.spawnedTaskId)
                }
            }
            is PendingUndoAction.DeleteTask -> {
                viewModelScope.launch {
                    repository.restoreDeletedTask(action.snapshot)
                }
            }
        }
    }

    private fun commitPendingCompletion(task: TaskEntity) {
        undoTimerJob = null
        pendingUndo = null
        _undoBanner.value = null
        viewModelScope.launch {
            repository.markTaskCompleted(task)
            _pendingCompletedIds.update { it - task.id }
        }
    }

    private fun flushPendingUndoNow() {
        undoTimerJob?.cancel()
        undoTimerJob = null
        val current = pendingUndo
        pendingUndo = null
        _undoBanner.value = null
        if (current is PendingUndoAction.CompleteTask) {
            viewModelScope.launch {
                repository.markTaskCompleted(current.task)
                _pendingCompletedIds.update { it - current.task.id }
            }
        }
    }

    fun restoreCompletedTask(task: TaskEntity) {
        viewModelScope.launch { repository.restoreTask(task) }
    }

    fun deleteCompletedTaskPermanently(task: TaskEntity) {
        viewModelScope.launch { repository.deleteTask(task) }
    }

    fun clearAllCompleted() {
        viewModelScope.launch {
            repository.clearAllCompleted()
            showInfoToast("Cleared completed tasks")
        }
    }

    fun clearOlderCompleted() {
        viewModelScope.launch {
            val count = repository.clearCompletedOlderThanDays(7)
            showInfoToast(
                when (count) {
                    0 -> "No completed tasks older than 7 days"
                    1 -> "Cleared 1 older task"
                    else -> "Cleared $count older tasks"
                }
            )
        }
    }

    // --- Reordering ---
    fun commitTaskOrder(categoryId: String?, orderedTasks: List<TaskEntity>) {
        viewModelScope.launch { repository.commitTaskOrderInCategory(categoryId, orderedTasks) }
    }

    fun moveTaskToCategory(task: TaskEntity, targetCategoryId: String?, insertAtStart: Boolean = false) {
        viewModelScope.launch {
            repository.moveTaskToCategory(task, targetCategoryId, insertAtStart)
        }
    }

    fun moveTaskUpDown(categoryId: String?, tasksInCat: List<TaskEntity>, taskId: String, delta: Int) {
        val idx = tasksInCat.indexOfFirst { it.id == taskId }
        val target = idx + delta
        if (idx < 0 || target !in tasksInCat.indices) return
        val mutable = tasksInCat.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(target, item)
        commitTaskOrder(categoryId, mutable)
    }

    fun moveCategoryUpDown(categories: List<CategoryEntity>, categoryId: String, delta: Int) {
        val idx = categories.indexOfFirst { it.id == categoryId }
        val target = idx + delta
        if (idx < 0 || target !in categories.indices) return
        val mutable = categories.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(target, item)
        reorderCategories(mutable)
    }

    // --- Sub-tasks ---
    fun addSubTask(taskId: String, title: String) {
        viewModelScope.launch { repository.addSubTask(taskId, title) }
    }

    fun toggleSubTask(subTask: SubTaskEntity) {
        viewModelScope.launch { repository.toggleSubTask(subTask) }
    }

    fun renameSubTask(subTask: SubTaskEntity, newTitle: String) {
        viewModelScope.launch { repository.renameSubTask(subTask, newTitle) }
    }

    fun deleteSubTask(subTaskId: String) {
        viewModelScope.launch { repository.deleteSubTask(subTaskId) }
    }

    fun reorderSubTasks(ordered: List<SubTaskEntity>) {
        viewModelScope.launch { repository.reorderSubTasks(ordered) }
    }

    // --- Preferences ---
    fun setDefaultPriority(priority: Priority) {
        viewModelScope.launch { repository.setDefaultPriority(priority) }
    }

    fun setDefaultReminderOffset(minutes: Int?) {
        viewModelScope.launch { repository.setDefaultReminderOffset(minutes) }
    }

    fun setThemeMode(mode: com.example.data.ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setSwipeLeftAction(action: SwipeAction) {
        viewModelScope.launch { repository.setSwipeLeftAction(action) }
    }

    fun setSwipeRightAction(action: SwipeAction) {
        viewModelScope.launch { repository.setSwipeRightAction(action) }
    }

    fun setShowPriorityBadges(enabled: Boolean) {
        viewModelScope.launch { repository.setShowPriorityBadges(enabled) }
    }

    // --- Backup / Restore ---
    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            repository.importBackupJson(json)
                .onSuccess { count -> showInfoToast("Restored $count tasks from backup") }
                .onFailure { showInfoToast("Could not read backup file") }
        }
    }

    fun rescheduleReminders() {
        viewModelScope.launch { repository.rescheduleAllReminders() }
    }

    override fun onCleared() {
        flushPendingUndoNow()
        super.onCleared()
    }
}
