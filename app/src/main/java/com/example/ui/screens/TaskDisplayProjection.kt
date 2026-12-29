package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.TaskDueFilter
import com.example.data.TaskGrouping
import com.example.data.TaskSortOrder
import com.example.data.TaskWithSubTasks
import com.example.ui.QuickFilter
import com.example.ui.components.categoryIconVector
import com.example.ui.components.parseCategoryColor
import com.example.ui.theme.SixtyColorPalette

data class BoardColumnData(
    val id: String,
    val title: String,
    val accentColor: Color,
    val icon: ImageVector? = null,
    val targetCategoryId: String? = null,
    val targetPriority: Priority? = null,
    val targetDueDateKey: String? = null,
    val clearsDueDate: Boolean = false,
    val isCategoryColumn: Boolean = false,
    val isUncategorizedColumn: Boolean = false,
    val tasks: List<TaskWithSubTasks> = emptyList(),
    val isCurrentTargetFor: (TaskWithSubTasks) -> Boolean = { false }
)

fun matchesDueFilter(dueDate: String?, filter: TaskDueFilter, todayKey: String): Boolean {
    return when (filter) {
        TaskDueFilter.ALL -> true
        TaskDueFilter.OVERDUE -> !dueDate.isNullOrBlank() && dueDate < todayKey
        TaskDueFilter.TODAY -> dueDate == todayKey
        TaskDueFilter.NEXT_7_DAYS -> {
            if (dueDate.isNullOrBlank()) false
            else {
                val endKey = DateUtils.plusDaysKey(todayKey, 7)
                dueDate in todayKey..endKey
            }
        }
        TaskDueFilter.NO_DATE -> dueDate.isNullOrBlank()
    }
}

fun filterTasksForDisplay(
    tasks: List<TaskWithSubTasks>,
    searchQuery: String,
    quickFilter: QuickFilter,
    dueFilter: TaskDueFilter,
    todayKey: String = DateUtils.todayKey()
): List<TaskWithSubTasks> {
    val q = searchQuery.trim().lowercase()
    return tasks.filter { tws ->
        val matchesQuery = if (q.isEmpty()) true else {
            tws.task.title.lowercase().contains(q) ||
                (tws.task.description?.lowercase()?.contains(q) == true) ||
                tws.subTasks.any { it.title.lowercase().contains(q) }
        }
        val matchesQuick = when (quickFilter) {
            QuickFilter.All -> true
            is QuickFilter.ByPriority -> tws.task.priorityEnum == quickFilter.priority
            is QuickFilter.ByCategory -> tws.task.categoryId == quickFilter.categoryId
        }
        val matchesDue = matchesDueFilter(tws.task.dueDate, dueFilter, todayKey)
        matchesQuery && matchesQuick && matchesDue
    }
}

fun sortTasksForDisplay(
    tasks: List<TaskWithSubTasks>,
    sortOrder: TaskSortOrder
): List<TaskWithSubTasks> {
    return when (sortOrder) {
        TaskSortOrder.MANUAL -> tasks.sortedBy { it.task.sortOrder }
        TaskSortOrder.SMART -> tasks.sortedWith(
            compareBy<TaskWithSubTasks> { it.task.dueDate.isNullOrBlank() }
                .thenBy { it.task.dueDate ?: "9999-99-99" }
                .thenBy { it.task.priorityEnum.sortRank }
                .thenBy { it.task.sortOrder }
        )
        TaskSortOrder.DUE_DATE -> tasks.sortedWith(
            compareBy<TaskWithSubTasks> { it.task.dueDate.isNullOrBlank() }
                .thenBy { it.task.dueDate ?: "9999-99-99" }
                .thenBy { it.task.dueTime ?: "99:99" }
                .thenBy { it.task.sortOrder }
        )
        TaskSortOrder.PRIORITY -> tasks.sortedWith(
            compareBy<TaskWithSubTasks> { it.task.priorityEnum.sortRank }
                .thenBy { it.task.dueDate.isNullOrBlank() }
                .thenBy { it.task.dueDate ?: "9999-99-99" }
                .thenBy { it.task.sortOrder }
        )
    }
}

fun buildBoardColumns(
    grouping: TaskGrouping,
    sortOrder: TaskSortOrder,
    categories: List<CategoryEntity>,
    filteredTasks: List<TaskWithSubTasks>,
    activeFilter: QuickFilter,
    hasActiveFiltering: Boolean,
    colors: SixtyColorPalette,
    todayKey: String = DateUtils.todayKey()
): List<BoardColumnData> {
    return when (grouping) {
        TaskGrouping.CATEGORY -> {
            val cols = mutableListOf<BoardColumnData>()
            val visibleCategories = when (activeFilter) {
                is QuickFilter.ByCategory -> categories.filter { it.id == activeFilter.categoryId }
                else -> categories
            }
            visibleCategories.forEach { category ->
                val catTasks = sortTasksForDisplay(
                    filteredTasks.filter { it.task.categoryId == category.id },
                    sortOrder
                )
                if (hasActiveFiltering && activeFilter !is QuickFilter.ByCategory && catTasks.isEmpty()) {
                    return@forEach
                }
                cols.add(
                    BoardColumnData(
                        id = "cat_${category.id}",
                        title = category.name,
                        accentColor = parseCategoryColor(category.colorHex, colors.cobalt),
                        icon = categoryIconVector(category.iconOption),
                        targetCategoryId = category.id,
                        isCategoryColumn = true,
                        tasks = catTasks,
                        isCurrentTargetFor = { it.task.categoryId == category.id }
                    )
                )
            }
            val uncatTasks = sortTasksForDisplay(
                filteredTasks.filter { it.task.categoryId == null },
                sortOrder
            )
            if (uncatTasks.isNotEmpty() && activeFilter !is QuickFilter.ByCategory) {
                cols.add(
                    BoardColumnData(
                        id = "cat_uncategorised",
                        title = "Unassigned",
                        accentColor = colors.subtleInk,
                        targetCategoryId = null,
                        isCategoryColumn = true,
                        isUncategorizedColumn = true,
                        tasks = uncatTasks,
                        isCurrentTargetFor = { it.task.categoryId == null }
                    )
                )
            }
            cols
        }

        TaskGrouping.PRIORITY -> {
            val orderedPriorities = listOf(Priority.RED, Priority.AMBER, Priority.GREEN, Priority.NONE)
            orderedPriorities.mapNotNull { priority ->
                if (activeFilter is QuickFilter.ByPriority && activeFilter.priority != priority) {
                    return@mapNotNull null
                }
                val pTasks = sortTasksForDisplay(
                    filteredTasks.filter { it.task.priorityEnum == priority },
                    sortOrder
                )
                BoardColumnData(
                    id = "prio_${priority.dbValue}",
                    title = priority.label,
                    accentColor = colors.dotFor(priority),
                    targetPriority = priority,
                    tasks = pTasks,
                    isCurrentTargetFor = { it.task.priorityEnum == priority }
                )
            }
        }

        TaskGrouping.DUE_DATE -> {
            val tomorrowKey = DateUtils.plusDaysKey(todayKey, 1)
            val weekEndKey = DateUtils.plusDaysKey(todayKey, 7)
            val laterKey = DateUtils.plusDaysKey(todayKey, 8)
            listOf(
                BoardColumnData(
                    id = "due_overdue",
                    title = "Overdue",
                    accentColor = colors.ragRedDot,
                    targetDueDateKey = todayKey, // Moving into Overdue reschedules cleanly to Today
                    tasks = sortTasksForDisplay(
                        filteredTasks.filter { !it.task.dueDate.isNullOrBlank() && it.task.dueDate < todayKey },
                        sortOrder
                    ),
                    isCurrentTargetFor = { !it.task.dueDate.isNullOrBlank() && it.task.dueDate < todayKey }
                ),
                BoardColumnData(
                    id = "due_today",
                    title = "Today",
                    accentColor = colors.cobalt,
                    targetDueDateKey = todayKey,
                    tasks = sortTasksForDisplay(
                        filteredTasks.filter { it.task.dueDate == todayKey },
                        sortOrder
                    ),
                    isCurrentTargetFor = { it.task.dueDate == todayKey }
                ),
                BoardColumnData(
                    id = "due_upcoming",
                    title = "Next 7 days",
                    accentColor = colors.teal,
                    targetDueDateKey = tomorrowKey,
                    tasks = sortTasksForDisplay(
                        filteredTasks.filter {
                            !it.task.dueDate.isNullOrBlank() &&
                                it.task.dueDate > todayKey &&
                                it.task.dueDate <= weekEndKey
                        },
                        sortOrder
                    ),
                    isCurrentTargetFor = {
                        !it.task.dueDate.isNullOrBlank() &&
                            it.task.dueDate > todayKey &&
                            it.task.dueDate <= weekEndKey
                    }
                ),
                BoardColumnData(
                    id = "due_later",
                    title = "Later",
                    accentColor = colors.ragAmberDot,
                    targetDueDateKey = laterKey,
                    tasks = sortTasksForDisplay(
                        filteredTasks.filter {
                            !it.task.dueDate.isNullOrBlank() && it.task.dueDate > weekEndKey
                        },
                        sortOrder
                    ),
                    isCurrentTargetFor = { !it.task.dueDate.isNullOrBlank() && it.task.dueDate > weekEndKey }
                ),
                BoardColumnData(
                    id = "due_none",
                    title = "No date",
                    accentColor = colors.subtleInk,
                    clearsDueDate = true,
                    tasks = sortTasksForDisplay(
                        filteredTasks.filter { it.task.dueDate.isNullOrBlank() },
                        sortOrder
                    ),
                    isCurrentTargetFor = { it.task.dueDate.isNullOrBlank() }
                )
            )
        }
    }
}
