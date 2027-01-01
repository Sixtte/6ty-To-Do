package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SixtyApp
import com.example.calendar.GCalSyncOutcome
import com.example.calendar.GoogleCalendarAuthManager
import com.example.calendar.GoogleCalendarSyncUiState
import com.example.data.AppPreferences
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.ExternalCalendarEventEntity
import com.example.data.JournalEntryEntity
import com.example.data.PreferredWindow
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.SubTaskEntity
import com.example.data.SwipeAction
import com.example.data.TaskDueFilter
import com.example.data.TaskEntity
import com.example.data.TaskGrouping
import com.example.data.TaskSortOrder
import com.example.data.TaskViewLayout
import com.example.data.TaskWithSubTasks
import com.example.scheduling.PlanProposal
import com.example.scheduling.ScheduleConfig
import com.example.scheduling.ScheduleEngine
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

data class CategoryActivityStat(
    val categoryId: String?,
    val name: String,
    val colorHex: String?,
    val iconName: String?,
    val completedThisWeek: Int,
    val activeCount: Int
)

data class StreakBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progressLabel: String
)

data class HomeUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val activeTasks: List<TaskWithSubTasks> = emptyList(),
    val completedTasks: List<TaskWithSubTasks> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val externalCalendarEvents: List<ExternalCalendarEventEntity> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val searchQuery: String = "",
    val activeFilter: QuickFilter = QuickFilter.All,
    val pendingCompletedIds: Set<String> = emptySet(),
    val undoBanner: UndoBannerState? = null,
    val isLoaded: Boolean = false,
    val gcalPendingCount: Int = 0,
    val gcalIsSyncing: Boolean = false,
    val gcalSyncError: String? = null,
    val gcalNeedsReauth: Boolean = false
) {
    fun journalEntryFor(dateKey: String): JournalEntryEntity? =
        journalEntries.firstOrNull { it.dateKey == dateKey }

    fun journalEntriesForMonth(yearMonthPrefix: String): List<JournalEntryEntity> =
        journalEntries.filter { it.dateKey.startsWith(yearMonthPrefix) }

    val journalStreakDays: Int
        get() = com.example.ui.components.GratitudeConstellationEngine.computeStreakDays(journalEntries)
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

    private val allCompletionIsoDates: List<String?>
        get() {
            val list = completedTasks.map { it.task.completedAt }.toMutableList()
            repeat(pendingCompletedIds.size) { list.add(DateUtils.nowIsoUtc()) }
            return list
        }

    val currentStreakDays: Int
        get() = DateUtils.computeStreakDays(allCompletionIsoDates)

    val bestStreakDays: Int
        get() = maxOf(DateUtils.computeBestStreakDays(allCompletionIsoDates), currentStreakDays)

    val weeklyCompletedCounts: List<Pair<String, Int>>
        get() = DateUtils.weeklyCompletionSeries(allCompletionIsoDates)

    val weeklyCompletedTasks: List<TaskEntity>
        get() {
            val today = DateUtils.todayKey()
            val finishedThisWeek = completedTasks
                .map { it.task }
                .filter { DateUtils.isCompletedInLast7Days(it.completedAt, today) }
            val pendingNow = activeTasks
                .map { it.task }
                .filter { pendingCompletedIds.contains(it.id) }
            return finishedThisWeek + pendingNow
        }

    val weeklyCompletedTotal: Int
        get() = weeklyCompletedTasks.size

    val weeklyPriorityBreakdown: Map<Priority, Int>
        get() {
            val weekly = weeklyCompletedTasks
            return Priority.entries.associateWith { p -> weekly.count { it.priorityEnum == p } }
        }

    val activePriorityBreakdown: Map<Priority, Int>
        get() {
            val active = activeTasks.map { it.task }.filter { !pendingCompletedIds.contains(it.id) }
            return Priority.entries.associateWith { p -> active.count { it.priorityEnum == p } }
        }

    val weeklyCategoryStats: List<CategoryActivityStat>
        get() {
            val weekly = weeklyCompletedTasks
            val open = activeTasks.map { it.task }.filter { !pendingCompletedIds.contains(it.id) }
            val stats = categories.map { cat ->
                CategoryActivityStat(
                    categoryId = cat.id,
                    name = cat.name,
                    colorHex = cat.colorHex,
                    iconName = cat.iconName,
                    completedThisWeek = weekly.count { it.categoryId == cat.id },
                    activeCount = open.count { it.categoryId == cat.id }
                )
            }.toMutableList()

            val uncatWeekly = weekly.count { it.categoryId == null }
            val uncatOpen = open.count { it.categoryId == null }
            if (uncatWeekly > 0 || uncatOpen > 0) {
                stats.add(
                    CategoryActivityStat(
                        categoryId = null,
                        name = "Uncategorised",
                        colorHex = null,
                        iconName = null,
                        completedThisWeek = uncatWeekly,
                        activeCount = uncatOpen
                    )
                )
            }
            return stats.sortedWith(
                compareByDescending<CategoryActivityStat> { it.completedThisWeek }
                    .thenByDescending { it.activeCount }
                    .thenBy { it.name.lowercase() }
            )
        }

    val totalXp: Int
        get() {
            val allDone = completedTasks.map { it.task } +
                activeTasks.map { it.task }.filter { pendingCompletedIds.contains(it.id) }
            return allDone.sumOf {
                when (it.priorityEnum) {
                    Priority.RED -> 30
                    Priority.AMBER -> 20
                    Priority.GREEN -> 10
                    Priority.NONE -> 5
                }
            }
        }

    val weeklyXp: Int
        get() = weeklyCompletedTasks.sumOf {
            when (it.priorityEnum) {
                Priority.RED -> 30
                Priority.AMBER -> 20
                Priority.GREEN -> 10
                Priority.NONE -> 5
            }
        }

    val xpPerLevel: Int get() = 150

    val streakLevel: Int
        get() = (totalXp / xpPerLevel) + 1

    val xpIntoCurrentLevel: Int
        get() = totalXp % xpPerLevel

    val streakLevelTitle: String
        get() = when {
            streakLevel >= 10 -> "Legend"
            streakLevel >= 7 -> "Unstoppable"
            streakLevel >= 5 -> "Momentum"
            streakLevel >= 3 -> "Consistent"
            streakLevel >= 2 -> "Focused"
            else -> "Starter"
        }

    val streakBadges: List<StreakBadge>
        get() {
            val allDone = completedTasks.map { it.task } +
                activeTasks.map { it.task }.filter { pendingCompletedIds.contains(it.id) }
            val totalDone = allDone.size
            val highDone = allDone.count { it.priorityEnum == Priority.RED }
            val distinctCats = allDone.mapNotNull { it.categoryId }.toSet().size
            val best = bestStreakDays
            return listOf(
                StreakBadge(
                    id = "first_spark",
                    title = "First Spark",
                    subtitle = "Complete your 1st task",
                    unlocked = totalDone >= 1,
                    progressLabel = "${totalDone.coerceAtMost(1)}/1"
                ),
                StreakBadge(
                    id = "streak_3",
                    title = "3-Day Flame",
                    subtitle = "Hit a 3-day streak",
                    unlocked = best >= 3,
                    progressLabel = "${best.coerceAtMost(3)}/3d"
                ),
                StreakBadge(
                    id = "streak_7",
                    title = "Week Warrior",
                    subtitle = "Hit a 7-day streak",
                    unlocked = best >= 7,
                    progressLabel = "${best.coerceAtMost(7)}/7d"
                ),
                StreakBadge(
                    id = "high_impact",
                    title = "High Impact",
                    subtitle = "Finish 3 High tasks",
                    unlocked = highDone >= 3,
                    progressLabel = "${highDone.coerceAtMost(3)}/3"
                ),
                StreakBadge(
                    id = "all_rounder",
                    title = "All-Rounder",
                    subtitle = "Finish in 2+ categories",
                    unlocked = distinctCats >= 2,
                    progressLabel = "${distinctCats.coerceAtMost(2)}/2"
                ),
                StreakBadge(
                    id = "momentum_25",
                    title = "25 Done",
                    subtitle = "Complete 25 total tasks",
                    unlocked = totalDone >= 25,
                    progressLabel = "${totalDone.coerceAtMost(25)}/25"
                )
            )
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
    private val gcalAuthManager = (application as SixtyApp).gcalAuthManager
    private val gcalSyncManager = (application as SixtyApp).gcalSyncManager

    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow<QuickFilter>(QuickFilter.All)
    private val _pendingCompletedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _undoBanner = MutableStateFlow<UndoBannerState?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)
    private val _planProposal = MutableStateFlow<PlanProposal?>(null)

    private var pendingUndo: PendingUndoAction? = null
    private var undoTimerJob: Job? = null

    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()
    val planProposal: StateFlow<PlanProposal?> = _planProposal.asStateFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.categories,
        repository.activeTasks,
        repository.completedTasks,
        repository.journalEntries,
        repository.externalCalendarEvents,
        repository.preferences,
        _searchQuery,
        _activeFilter,
        _pendingCompletedIds,
        _undoBanner,
        repository.observePendingCalendarCount(),
        gcalSyncManager.uiState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val categories = values[0] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val activeTasks = values[1] as List<TaskWithSubTasks>
        @Suppress("UNCHECKED_CAST")
        val completedTasks = values[2] as List<TaskWithSubTasks>
        @Suppress("UNCHECKED_CAST")
        val journalEntries = values[3] as List<JournalEntryEntity>
        @Suppress("UNCHECKED_CAST")
        val externalEvents = values[4] as List<ExternalCalendarEventEntity>
        val preferences = values[5] as AppPreferences
        val searchQuery = values[6] as String
        val activeFilter = values[7] as QuickFilter
        @Suppress("UNCHECKED_CAST")
        val pendingIds = values[8] as Set<String>
        val undoBanner = values[9] as UndoBannerState?
        val gcalPendingCount = values[10] as Int
        val gcalSyncState = values[11] as GoogleCalendarSyncUiState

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
            journalEntries = journalEntries,
            externalCalendarEvents = externalEvents,
            preferences = preferences,
            searchQuery = searchQuery,
            activeFilter = safeFilter,
            pendingCompletedIds = pendingIds,
            undoBanner = undoBanner,
            isLoaded = true,
            gcalPendingCount = gcalPendingCount,
            gcalIsSyncing = gcalSyncState.isSyncing,
            gcalSyncError = gcalSyncState.lastError,
            gcalNeedsReauth = gcalSyncState.needsReauth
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
        recurrenceEndDate: String? = null,
        durationMinutes: Int = ScheduleConfig.DEFAULT_DURATION_MINUTES,
        preferredWindow: PreferredWindow? = null,
        parsedTimeDismissed: Boolean = false,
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
                recurrence = recurrence,
                recurrenceEndDate = recurrenceEndDate,
                durationMinutes = durationMinutes,
                preferredWindow = preferredWindow,
                parsedTimeDismissed = parsedTimeDismissed
            )
            onCreated?.invoke(task)
        }
    }

    fun updateTaskDuration(task: TaskEntity, durationMinutes: Int) {
        val clamped = durationMinutes.coerceIn(
            ScheduleConfig.MIN_DURATION_MINUTES,
            ScheduleConfig.MAX_DURATION_MINUTES
        )
        if (task.safeDurationMinutes == clamped) return
        viewModelScope.launch {
            repository.updateTask(task.copy(durationMinutes = clamped))
        }
    }

    // --- Preview-first Plan it scheduling ---
    fun proposePlanForTask(
        task: TaskEntity,
        requestedDateKey: String? = null,
        requestedTimeKey: String? = null,
        durationOverrideMinutes: Int? = null
    ) {
        val snapshot = uiState.value
        val activeEntities = snapshot.activeTasks
            .map { it.task }
            .filter { !snapshot.pendingCompletedIds.contains(it.id) }
        val proposal = ScheduleEngine.proposeSlot(
            task = task,
            activeTasks = activeEntities,
            externalEvents = snapshot.externalCalendarEvents,
            requestedDateKey = requestedDateKey,
            requestedTimeKey = requestedTimeKey,
            durationOverrideMinutes = durationOverrideMinutes,
            searchAttempt = 0
        )
        _planProposal.value = proposal
    }

    fun proposeNextSlot() {
        val current = _planProposal.value ?: return
        val snapshot = uiState.value
        val task = snapshot.activeTasks.firstOrNull { it.task.id == current.taskId }?.task ?: return
        val activeEntities = snapshot.activeTasks
            .map { it.task }
            .filter { !snapshot.pendingCompletedIds.contains(it.id) }
        val next = ScheduleEngine.proposeSlot(
            task = task,
            activeTasks = activeEntities,
            externalEvents = snapshot.externalCalendarEvents,
            durationOverrideMinutes = current.durationMinutes,
            skipAfterDateKey = current.dateKey,
            skipAfterMinute = current.startMinute,
            searchAttempt = current.searchAttempt + 1
        )
        _planProposal.value = next
    }

    fun adjustPlanProposal(
        dateKey: String,
        startMinute: Int,
        durationMinutes: Int
    ) {
        val current = _planProposal.value ?: return
        val snapshot = uiState.value
        val clampedDuration = durationMinutes.coerceIn(
            ScheduleConfig.MIN_DURATION_MINUTES,
            ScheduleConfig.MAX_DURATION_MINUTES
        )
        val clampedStart = startMinute.coerceIn(0, 24 * 60 - clampedDuration)
        val clampedEnd = (clampedStart + clampedDuration).coerceAtMost(24 * 60)
        val activeEntities = snapshot.activeTasks
            .map { it.task }
            .filter { !snapshot.pendingCompletedIds.contains(it.id) }
        val conflicts = ScheduleEngine.findConflicts(
            dateKey = dateKey,
            startMinute = clampedStart,
            endMinute = clampedEnd,
            activeTasks = activeEntities,
            externalEvents = snapshot.externalCalendarEvents,
            excludeTaskId = current.taskId
        )
        val conflictNote = if (conflicts.isNotEmpty()) {
            val first = conflicts.first()
            "Overlaps ${first.label}${if (first.isFixed) " (Fixed)" else ""}"
        } else {
            null
        }
        _planProposal.value = current.copy(
            dateKey = dateKey,
            startMinute = clampedStart,
            endMinute = clampedEnd,
            durationMinutes = clampedDuration,
            hasConflictAdjustment = conflicts.isNotEmpty(),
            conflictSummary = conflictNote
        )
    }

    fun acceptPlanProposal() {
        val proposal = _planProposal.value ?: return
        _planProposal.value = null
        val task = uiState.value.activeTasks.firstOrNull { it.task.id == proposal.taskId }?.task ?: return
        val nextAnchor = if (task.recurrenceEnum == RecurrenceRule.MONTHLY) {
            DateUtils.dayOfMonthFromKey(proposal.dateKey)
        } else {
            task.recurrenceAnchorDay
        }
        viewModelScope.launch {
            repository.updateTask(
                task.copy(
                    dueDate = proposal.dateKey,
                    dueTime = proposal.startTimeKey,
                    durationMinutes = proposal.durationMinutes,
                    recurrenceAnchorDay = nextAnchor
                )
            )
            showInfoToast("Planned for ${proposal.formatWindow()}")
        }
    }

    fun dismissPlanProposal() {
        _planProposal.value = null
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch { repository.updateTask(task) }
    }

    fun updateTaskPriority(task: TaskEntity, priority: Priority) {
        if (task.priorityEnum == priority) return
        viewModelScope.launch {
            repository.updateTask(task.copy(priority = priority.dbValue))
        }
    }

    fun updateTaskDueDate(task: TaskEntity, dueDate: String?) {
        if (task.dueDate == dueDate) return
        val nextAnchor = if (task.recurrenceEnum == RecurrenceRule.MONTHLY) {
            DateUtils.dayOfMonthFromKey(dueDate)
        } else null
        val nextEndDate = if (dueDate != null && task.recurrenceEndDate != null && task.recurrenceEndDate >= dueDate) {
            task.recurrenceEndDate
        } else null
        viewModelScope.launch {
            repository.updateTask(
                task.copy(
                    dueDate = dueDate,
                    dueTime = if (dueDate == null) null else task.dueTime,
                    reminderOffsetMins = if (dueDate == null) null else task.reminderOffsetMins,
                    recurrenceAnchorDay = nextAnchor,
                    recurrenceEndDate = nextEndDate
                )
            )
        }
    }

    fun cycleTaskPriority(task: TaskEntity) {
        val next = when (task.priorityEnum) {
            Priority.RED -> Priority.AMBER
            Priority.AMBER -> Priority.GREEN
            Priority.GREEN -> Priority.NONE
            Priority.NONE -> Priority.RED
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
        val repeatNote = if (task.recurrenceEnum != RecurrenceRule.NONE) {
            val nextDate = DateUtils.nextOccurrenceDateKey(
                baseDateKey = task.dueDate,
                rule = task.recurrenceEnum,
                anchorDayOfMonth = task.recurrenceAnchorDay ?: DateUtils.dayOfMonthFromKey(task.dueDate),
                endDateKey = task.recurrenceEndDate
            )
            if (nextDate != null) " · next scheduled" else " · series ended"
        } else ""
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

    fun setPushRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setPushRemindersEnabled(enabled) }
    }

    fun setNotificationPromptShown(shown: Boolean) {
        viewModelScope.launch { repository.setNotificationPromptShown(shown) }
    }

    fun setTaskViewLayout(layout: TaskViewLayout) {
        viewModelScope.launch { repository.setTaskViewLayout(layout) }
    }

    fun setTaskGrouping(grouping: TaskGrouping) {
        viewModelScope.launch { repository.setTaskGrouping(grouping) }
    }

    fun setTaskSortOrder(sortOrder: TaskSortOrder) {
        viewModelScope.launch { repository.setTaskSortOrder(sortOrder) }
    }

    fun setTaskDueFilter(filter: TaskDueFilter) {
        viewModelScope.launch { repository.setTaskDueFilter(filter) }
    }

    fun resetDisplaySettings() {
        viewModelScope.launch { repository.resetDisplaySettings() }
    }

    // --- Gratitude Journal ---
    fun saveJournalEntry(dateKey: String, itemOne: String, itemTwo: String, mood: String? = null) {
        viewModelScope.launch {
            repository.saveJournalEntry(dateKey, itemOne, itemTwo, mood)
        }
    }

    fun deleteJournalEntry(dateKey: String) {
        viewModelScope.launch {
            repository.deleteJournalEntry(dateKey)
            showInfoToast("Journal entry deleted")
        }
    }

    fun setJournalEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setJournalEnabled(enabled) }
    }

    fun setJournalPromptShown(shown: Boolean) {
        viewModelScope.launch { repository.setJournalPromptShown(shown) }
    }

    fun setJournalReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setJournalReminderEnabled(enabled) }
    }

    fun setJournalReminderTime(timeKey: String) {
        viewModelScope.launch { repository.setJournalReminderTime(timeKey) }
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

    // --- Google Calendar ---
    fun getGCalAuthManager(): GoogleCalendarAuthManager = gcalAuthManager

    fun showGCalMessage(message: String) {
        showInfoToast(message)
    }

    fun onGCalAuthorizedForConnect(accessToken: String) {
        viewModelScope.launch {
            val email = gcalSyncManager.fetchAccountEmail(accessToken) ?: "Google account"
            repository.connectGoogleCalendar(email)
            when (val result = gcalSyncManager.syncWithToken(accessToken)) {
                is GCalSyncOutcome.Synced -> {
                    val total = result.upsertedCount + result.deletedCount
                    showInfoToast(
                        if (total > 0) "Google Calendar connected · synced $total ${if (total == 1) "task" else "tasks"}"
                        else "Google Calendar connected"
                    )
                }
                is GCalSyncOutcome.SkippedOfflineOrDisabled ->
                    showInfoToast("Google Calendar connected · will sync when online")
                is GCalSyncOutcome.NeedsReauth ->
                    showInfoToast("Please grant Calendar permission to finish linking")
                is GCalSyncOutcome.Failed ->
                    showInfoToast("Connected, but sync failed: ${result.message}")
            }
        }
    }

    fun syncGoogleCalendarWithToken(accessToken: String) {
        viewModelScope.launch {
            when (val result = gcalSyncManager.syncWithToken(accessToken)) {
                is GCalSyncOutcome.Synced -> {
                    val total = result.upsertedCount + result.deletedCount
                    showInfoToast(
                        if (total > 0) "Synced $total ${if (total == 1) "change" else "changes"} to Google Calendar"
                        else "Google Calendar is up to date"
                    )
                }
                is GCalSyncOutcome.SkippedOfflineOrDisabled ->
                    showInfoToast("Offline — changes will sync when reconnected")
                is GCalSyncOutcome.NeedsReauth ->
                    showInfoToast("Please reconnect Google Calendar")
                is GCalSyncOutcome.Failed ->
                    showInfoToast(result.message)
            }
        }
    }

    fun setGCalSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setGCalSyncEnabled(enabled)
            if (enabled) {
                showInfoToast("Auto-sync to Google Calendar enabled")
            }
        }
    }

    fun disconnectGoogleCalendar() {
        val email = uiState.value.preferences.gcalAccountEmail
        viewModelScope.launch {
            gcalAuthManager.revokeAccess(email)
            repository.disconnectGoogleCalendar()
            gcalSyncManager.resetStateOnDisconnect()
            showInfoToast("Google Calendar disconnected")
        }
    }

    fun triggerQuietGCalSyncOnStart() {
        viewModelScope.launch {
            gcalSyncManager.syncSilentlyIfEnabled()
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
