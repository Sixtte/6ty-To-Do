package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.CategoryEntity
import com.example.data.CategoryIconOption
import com.example.data.CategoryTagPalette
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.SwipeAction
import com.example.data.TaskDueFilter
import com.example.data.TaskEntity
import com.example.data.TaskGrouping
import com.example.data.TaskSortOrder
import com.example.data.TaskViewLayout
import com.example.data.TaskWithSubTasks
import com.example.scheduling.ScheduleConfig
import com.example.ui.HomeUiState
import com.example.ui.QuickFilter
import com.example.ui.components.DirectionalTextWipe
import com.example.ui.components.PastelTaskRow
import com.example.ui.components.ReorderCategoriesBottomSheet
import com.example.ui.components.CalmGlassSurface
import com.example.ui.components.SixtyRibbonEmblem
import com.example.ui.components.SwipeActionContainer
import com.example.ui.components.TaskDisplayBottomSheet
import com.example.ui.components.categoryIconVector
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.components.parseCategoryColor
import com.example.ui.components.swipeActionSpec
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.delay

private sealed interface HomeListRow {
    val key: String

    data class CategoryHeaderRow(
        val category: CategoryEntity,
        val index: Int,
        val totalCount: Int
    ) : HomeListRow {
        override val key: String = "cat_${category.id}"
    }

    data class UncategorisedHeaderRow(val label: String = "Unassigned") : HomeListRow {
        override val key: String = "cat_uncategorised"
    }

    data class GroupHeaderRow(
        override val key: String,
        val label: String,
        val accentColor: Color,
        val count: Int
    ) : HomeListRow

    data class TaskRowItem(
        val item: TaskWithSubTasks,
        val categoryId: String?,
        val indexInCat: Int,
        val totalInCat: Int
    ) : HomeListRow {
        override val key: String = "task_${item.task.id}"
    }

    data class EmptyCategoryDropSlot(val categoryId: String) : HomeListRow {
        override val key: String = "empty_slot_$categoryId"
    }

    data class CategorySpacer(val id: String) : HomeListRow {
        override val key: String = "spacer_$id"
    }
}

private data class ActiveDrag(
    val key: String,
    val isCategory: Boolean,
    val taskId: String? = null,
    val categoryId: String? = null
)

private sealed interface TaskDropTarget {
    data class Category(val categoryId: String) : TaskDropTarget
    data class TaskPosition(
        val row: HomeListRow.TaskRowItem,
        val insertAfter: Boolean
    ) : TaskDropTarget
}

private data class CategoryDropTarget(
    val categoryId: String,
    val insertAfter: Boolean
)

@Composable
fun HomeScreen(
    state: HomeUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (QuickFilter) -> Unit,
    onTaskClick: (String) -> Unit,
    onTaskCompleteToggle: (TaskEntity) -> Unit,
    onCreateCategory: (String) -> Unit,
    onOpenQuickAdd: (String?) -> Unit,
    onOpenReminders: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onCommitTaskOrder: (String?, List<TaskEntity>) -> Unit,
    onMoveTaskToCategory: (TaskEntity, String?, Boolean) -> Unit,
    onMoveTaskUpDown: (String?, List<TaskEntity>, String, Int) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onMoveCategoryUpDown: (List<CategoryEntity>, String, Int) -> Unit,
    modifier: Modifier = Modifier,
    onRenameCategory: (CategoryEntity, String) -> Unit = { _, _ -> },
    onCreateCategoryWithStyle: ((String, String?, String?) -> Unit)? = null,
    onUpdateCategoryStyle: ((CategoryEntity, String?, String?, String?) -> Unit)? = null,
    onDeleteCategoryMoveTasks: (String, String?) -> Unit = { _, _ -> },
    onDeleteCategoryWithTasks: (String) -> Unit = {},
    onDeleteTask: (TaskWithSubTasks) -> Unit = {},
    onCycleTaskPriority: (TaskEntity) -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onOpenQuickAddWithDefaults: (String?, Priority?, String?) -> Unit = { catId, _, _ -> onOpenQuickAdd(catId) },
    onUpdateTaskPriority: (TaskEntity, Priority) -> Unit = { _, _ -> },
    onUpdateTaskDueDate: (TaskEntity, String?) -> Unit = { _, _ -> },
    onSetTaskViewLayout: (TaskViewLayout) -> Unit = {},
    onSetTaskGrouping: (TaskGrouping) -> Unit = {},
    onSetTaskSortOrder: (TaskSortOrder) -> Unit = {},
    onSetTaskDueFilter: (TaskDueFilter) -> Unit = {},
    onResetDisplaySettings: () -> Unit = {},
    onQuickAddInline: (
        title: String,
        dueDate: String?,
        dueTime: String?,
        durationMinutes: Int,
        parsedTimeDismissed: Boolean
    ) -> Unit = { _, _, _, _, _ -> },
    onUpdateTaskDuration: (TaskEntity, Int) -> Unit = { _, _ -> },
    onPlanItClick: (TaskEntity) -> Unit = {}
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var manageCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var renameCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var manageTaskTarget by remember { mutableStateOf<TaskWithSubTasks?>(null) }
    var taskPendingMoveDialog by remember { mutableStateOf<TaskEntity?>(null) }
    var taskPendingPriorityDialog by remember { mutableStateOf<TaskEntity?>(null) }
    var taskPendingDurationDialog by remember { mutableStateOf<TaskEntity?>(null) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showReorderCategoriesSheet by remember { mutableStateOf(false) }
    var scrollToBoardCategoryRequest by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var scrollNonce by remember { mutableIntStateOf(0) }
    var isSearchExpanded by remember { mutableStateOf(state.searchQuery.isNotBlank()) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.searchQuery) {
        if (state.searchQuery.isNotBlank()) {
            isSearchExpanded = true
        }
    }

    val activeLayout = state.preferences.taskViewLayout
    val activeGrouping = state.preferences.taskGrouping
    val activeSortOrder = state.preferences.taskSortOrder
    val activeDueFilter = state.preferences.taskDueFilter

    val filteredTasks = remember(state.activeTasks, state.searchQuery, state.activeFilter, activeDueFilter) {
        filterTasksForDisplay(
            tasks = state.activeTasks,
            searchQuery = state.searchQuery,
            quickFilter = state.activeFilter,
            dueFilter = activeDueFilter
        )
    }

    val uncategorisedTasks = remember(filteredTasks, activeSortOrder) {
        sortTasksForDisplay(filteredTasks.filter { it.task.categoryId == null }, activeSortOrder)
    }

    val hasAnyContent = state.categories.isNotEmpty() || state.activeTasks.isNotEmpty()
    val hasAnyFilter = state.activeFilter != QuickFilter.All ||
        state.searchQuery.isNotBlank() ||
        activeDueFilter != TaskDueFilter.ALL

    val boardColumns = remember(
        state.categories,
        filteredTasks,
        state.activeFilter,
        hasAnyFilter,
        activeGrouping,
        activeSortOrder,
        colors
    ) {
        buildBoardColumns(
            grouping = activeGrouping,
            sortOrder = activeSortOrder,
            categories = state.categories,
            filteredTasks = filteredTasks,
            activeFilter = state.activeFilter,
            hasActiveFiltering = hasAnyFilter,
            colors = colors
        )
    }

    val rows = remember(
        state.categories,
        filteredTasks,
        state.activeFilter,
        state.searchQuery,
        activeGrouping,
        activeSortOrder,
        activeDueFilter,
        colors
    ) {
        val result = mutableListOf<HomeListRow>()
        val isFiltered = state.activeFilter != QuickFilter.All ||
            state.searchQuery.isNotBlank() ||
            activeDueFilter != TaskDueFilter.ALL

        if (activeGrouping != TaskGrouping.CATEGORY) {
            val groupedCols = buildBoardColumns(
                grouping = activeGrouping,
                sortOrder = activeSortOrder,
                categories = state.categories,
                filteredTasks = filteredTasks,
                activeFilter = state.activeFilter,
                hasActiveFiltering = isFiltered,
                colors = colors
            )
            groupedCols.forEach { col ->
                if (col.tasks.isEmpty()) return@forEach
                result.add(
                    HomeListRow.GroupHeaderRow(
                        key = "grp_${col.id}",
                        label = col.title,
                        accentColor = col.accentColor,
                        count = col.tasks.size
                    )
                )
                col.tasks.forEachIndexed { idx, tws ->
                    result.add(HomeListRow.TaskRowItem(tws, tws.task.categoryId, idx, col.tasks.size))
                }
                result.add(HomeListRow.CategorySpacer(col.id))
            }
            return@remember result
        }

        val visibleCategories = when (val f = state.activeFilter) {
            is QuickFilter.ByCategory -> state.categories.filter { it.id == f.categoryId }
            else -> state.categories
        }

        visibleCategories.forEachIndexed { catIdx, category ->
            val catTasks = sortTasksForDisplay(
                filteredTasks.filter { it.task.categoryId == category.id },
                activeSortOrder
            )

            if (isFiltered && state.activeFilter !is QuickFilter.ByCategory && catTasks.isEmpty()) {
                return@forEachIndexed
            }

            result.add(HomeListRow.CategoryHeaderRow(category, catIdx, state.categories.size))

            if (catTasks.isEmpty()) {
                result.add(HomeListRow.EmptyCategoryDropSlot(category.id))
            } else {
                catTasks.forEachIndexed { idx, tws ->
                    result.add(HomeListRow.TaskRowItem(tws, category.id, idx, catTasks.size))
                }
            }
            result.add(HomeListRow.CategorySpacer(category.id))
        }

        if (uncategorisedTasks.isNotEmpty() && state.activeFilter !is QuickFilter.ByCategory) {
            result.add(HomeListRow.UncategorisedHeaderRow())
            uncategorisedTasks.forEachIndexed { idx, tws ->
                result.add(HomeListRow.TaskRowItem(tws, null, idx, uncategorisedTasks.size))
            }
            result.add(HomeListRow.CategorySpacer("uncat"))
        }

        result
    }

    var activeDrag by remember { mutableStateOf<ActiveDrag?>(null) }
    var dragFingerYInList by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var listTopInRoot by remember { mutableFloatStateOf(0f) }
    var listHeightPx by remember { mutableFloatStateOf(1f) }
    val itemBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    var activeDropTarget by remember { mutableStateOf<TaskDropTarget?>(null) }
    var activeCategoryDropTarget by remember { mutableStateOf<CategoryDropTarget?>(null) }
    val hoveredCategoryDropId: String? = (activeDropTarget as? TaskDropTarget.Category)?.categoryId
    val hoveredTaskDropKey: String? = (activeDropTarget as? TaskDropTarget.TaskPosition)?.row?.key
    val hoveredTaskInsertAfter: Boolean = (activeDropTarget as? TaskDropTarget.TaskPosition)?.insertAfter == true
    val currentRows by rememberUpdatedState(rows)
    val currentActiveTasks by rememberUpdatedState(state.activeTasks)
    val currentCategories by rememberUpdatedState(state.categories)

    fun resolveTaskDropTarget(
        dropY: Float,
        draggedTaskId: String,
        liveRows: List<HomeListRow>,
        validKeys: Set<String>
    ): TaskDropTarget? {
        // 1. Empty category drop zones always take priority when hovering directly over them
        itemBounds.entries.firstOrNull { (k, b) ->
            k in validKeys && k.startsWith("empty_slot_") &&
                dropY in (b.first - 16f)..(b.second + 16f)
        }?.let { (k, _) ->
            return TaskDropTarget.Category(k.removePrefix("empty_slot_"))
        }

        // 2. Category headers accept drops strictly inside the header bounds (+ small pad)
        //    so dropping just above the first task stays a precise TaskPosition drop.
        itemBounds.entries.firstOrNull { (k, b) ->
            k in validKeys && k.startsWith("cat_") && k != "cat_uncategorised" &&
                dropY in (b.first - 6f)..(b.second + 6f)
        }?.let { (k, _) ->
            return TaskDropTarget.Category(k.removePrefix("cat_"))
        }

        // 3. Otherwise snap to the nearest sibling task row (above or below its midpoint)
        val nearest = liveRows
            .filterIsInstance<HomeListRow.TaskRowItem>()
            .filter { it.item.task.id != draggedTaskId }
            .mapNotNull { candidate ->
                val b = itemBounds[candidate.key] ?: return@mapNotNull null
                Triple(candidate, b.first, b.second)
            }
            .minByOrNull { (_, top, bottom) ->
                kotlin.math.abs(dropY - (top + bottom) / 2f)
            } ?: return null

        val (row, top, bottom) = nearest
        return TaskDropTarget.TaskPosition(
            row = row,
            insertAfter = dropY > (top + bottom) / 2f
        )
    }

    fun resolveCategoryDropTarget(
        dropY: Float,
        draggedCategoryId: String,
        liveCategories: List<CategoryEntity>,
        validKeys: Set<String>
    ): CategoryDropTarget? {
        val nearest = liveCategories
            .filter { it.id != draggedCategoryId }
            .mapNotNull { candidate ->
                val key = "cat_${candidate.id}"
                val b = (if (key in validKeys) itemBounds[key] else null) ?: return@mapNotNull null
                Triple(candidate, b.first, b.second)
            }
            .minByOrNull { (_, top, bottom) ->
                kotlin.math.abs(dropY - (top + bottom) / 2f)
            } ?: return null

        val (cat, top, bottom) = nearest
        return CategoryDropTarget(
            categoryId = cat.id,
            insertAfter = dropY > (top + bottom) / 2f
        )
    }

    fun updateDropTarget(dropY: Float) {
        val drag = activeDrag ?: return
        val liveRows = currentRows
        val validKeys = liveRows.map { it.key }.toSet()
        if (drag.isCategory && drag.categoryId != null) {
            activeDropTarget = null
            activeCategoryDropTarget = resolveCategoryDropTarget(
                dropY = dropY,
                draggedCategoryId = drag.categoryId,
                liveCategories = currentCategories,
                validKeys = validKeys
            )
            return
        }
        if (drag.taskId == null) {
            activeDropTarget = null
            activeCategoryDropTarget = null
            return
        }
        activeCategoryDropTarget = null
        activeDropTarget = resolveTaskDropTarget(dropY, drag.taskId, liveRows, validKeys)
    }
    val currentUpdateDropTarget by rememberUpdatedState(::updateDropTarget)

    LaunchedEffect(rows) {
        val validKeys = rows.map { it.key }.toSet()
        itemBounds.keys.retainAll(validKeys)
    }

    LaunchedEffect(activeDrag != null) {
        if (activeDrag == null) return@LaunchedEffect
        val edgePx = with(density) { 80.dp.toPx() }
        while (activeDrag != null) {
            val y = dragFingerYInList
            val speed = when {
                y < edgePx -> -16f * (1f - (y / edgePx).coerceIn(0f, 1f))
                y > listHeightPx - edgePx -> 16f * (((y - (listHeightPx - edgePx)) / edgePx).coerceIn(0f, 1f))
                else -> 0f
            }
            if (speed != 0f) {
                val scrolled = listState.scrollBy(speed)
                if (scrolled != 0f) {
                    dragOffsetY += scrolled
                    currentUpdateDropTarget(dragFingerYInList)
                }
            }
            delay(16)
        }
    }

    fun finishDrag() {
        val drag = activeDrag ?: return
        val dropY = dragFingerYInList
        val liveRows = currentRows
        val validKeys = liveRows.map { it.key }.toSet()
        val liveCategories = currentCategories
        val liveActiveTasks = currentActiveTasks

        if (drag.isCategory && drag.categoryId != null) {
            val orderedCats = liveCategories.toMutableList()
            val fromIdx = orderedCats.indexOfFirst { it.id == drag.categoryId }
            if (fromIdx >= 0) {
                val target = activeCategoryDropTarget
                    ?: resolveCategoryDropTarget(dropY, drag.categoryId, liveCategories, validKeys)
                if (target != null) {
                    val moved = orderedCats.removeAt(fromIdx)
                    val refIdx = orderedCats.indexOfFirst { it.id == target.categoryId }
                    val insertIdx = when {
                        refIdx < 0 -> fromIdx
                        target.insertAfter -> (refIdx + 1).coerceAtMost(orderedCats.size)
                        else -> refIdx
                    }
                    if (insertIdx != fromIdx) {
                        orderedCats.add(insertIdx, moved)
                        onReorderCategories(orderedCats)
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
        } else if (!drag.isCategory && drag.taskId != null) {
            val task = liveActiveTasks.firstOrNull { it.task.id == drag.taskId }?.task
            if (task != null) {
                val target = activeDropTarget
                    ?: resolveTaskDropTarget(dropY, task.id, liveRows, validKeys)
                when (target) {
                    is TaskDropTarget.Category -> {
                        val targetCategoryId = target.categoryId
                        val currentCatIds = liveActiveTasks
                            .filter { it.task.categoryId == targetCategoryId }
                            .sortedBy { it.task.sortOrder }
                            .map { it.task.id }
                        val alreadyFirstInSameCat = targetCategoryId == drag.categoryId &&
                            currentCatIds.firstOrNull() == task.id
                        if (!alreadyFirstInSameCat) {
                            onMoveTaskToCategory(task, targetCategoryId, true)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                    is TaskDropTarget.TaskPosition -> {
                        val row = target.row
                        val targetCategoryId = row.categoryId
                        val currentCatIds = liveActiveTasks
                            .filter { it.task.categoryId == targetCategoryId }
                            .sortedBy { it.task.sortOrder }
                            .map { it.task.id }
                        val destTasks = liveActiveTasks
                            .filter { it.task.categoryId == targetCategoryId && it.task.id != task.id }
                            .map { it.task }
                            .sortedBy { it.sortOrder }
                            .toMutableList()
                        val refIndex = destTasks.indexOfFirst { it.id == row.item.task.id }
                        val insertIndex = when {
                            refIndex < 0 -> destTasks.size
                            target.insertAfter -> (refIndex + 1).coerceAtMost(destTasks.size)
                            else -> refIndex
                        }
                        destTasks.add(insertIndex, task)
                        if (targetCategoryId != drag.categoryId || destTasks.map { it.id } != currentCatIds) {
                            onCommitTaskOrder(targetCategoryId, destTasks)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                    null -> Unit
                }
            }
        }

        activeDrag = null
        dragOffsetY = 0f
        activeDropTarget = null
        activeCategoryDropTarget = null
    }
    val currentFinishDrag by rememberUpdatedState(::finishDrag)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .testTag("home_screen_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SixtyRibbonEmblem(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_brand_logo"),
                        lightOnDark = false
                    )
                    Text(
                        text = "Sydue",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.ink,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_brand_title")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quick 1-tap Light / Dark mode toggle
                    CalmGlassSurface(shape = CircleShape) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleDarkMode()
                            },
                            modifier = Modifier.testTag("home_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (colors.isDark) "Switch to light mode" else "Switch to dark mode",
                                tint = colors.ink,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    // Circular top-right utility bell button
                    Box {
                        CalmGlassSurface(shape = CircleShape) {
                            IconButton(
                                onClick = onOpenReminders,
                                modifier = Modifier.testTag("reminders_bell_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Upcoming reminders",
                                    tint = colors.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        if (state.upcomingReminders.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 9.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(colors.cobalt)
                                    .border(1.5.dp, colors.card, CircleShape)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DirectionalTextWipe(
                    key = "home_headline",
                    reduceMotion = reduceMotion,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Today's Planning",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                CalmGlassSurface(shape = CircleShape) {
                    IconButton(
                        onClick = {
                            if (isSearchExpanded) {
                                onSearchChange("")
                                isSearchExpanded = false
                            } else {
                                isSearchExpanded = true
                            }
                        },
                        modifier = Modifier.testTag("home_search_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = if (isSearchExpanded) "Close search" else "Search tasks",
                            tint = if (isSearchExpanded || state.searchQuery.isNotBlank()) colors.cobalt else colors.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isSearchExpanded,
                enter = if (reduceMotion) {
                    fadeIn(tween(1))
                } else {
                    expandVertically(tween(200), expandFrom = Alignment.Top) + fadeIn(tween(180))
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(1))
                } else {
                    shrinkVertically(tween(180), shrinkTowards = Alignment.Top) + fadeOut(tween(140))
                }
            ) {
                LaunchedEffect(Unit) {
                    delay(120)
                    runCatching { searchFocusRequester.requestFocus() }
                }
                SearchPillBar(
                    query = state.searchQuery,
                    onQueryChange = onSearchChange,
                    focusRequester = searchFocusRequester,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            if (state.totalTodayTarget > 0 || state.currentStreakDays > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                DailyProgressSummaryCard(
                    completedToday = state.completedTodayCount,
                    totalToday = state.totalTodayTarget,
                    progressFraction = state.dailyProgressFraction,
                    streakDays = state.currentStreakDays,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QuickFilterTile(
                    label = "All",
                    active = state.activeFilter == QuickFilter.All,
                    dotColor = null,
                    testTag = "filter_all",
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterChange(QuickFilter.All) }
                )
                QuickFilterTile(
                    label = "High",
                    active = state.activeFilter == QuickFilter.ByPriority(Priority.RED),
                    dotColor = colors.ragRedDot,
                    testTag = "filter_high",
                    modifier = Modifier.weight(1.06f),
                    onClick = { onFilterChange(QuickFilter.ByPriority(Priority.RED)) }
                )
                QuickFilterTile(
                    label = "Med",
                    active = state.activeFilter == QuickFilter.ByPriority(Priority.AMBER),
                    dotColor = colors.ragAmberDot,
                    testTag = "filter_medium",
                    modifier = Modifier.weight(1.06f),
                    onClick = { onFilterChange(QuickFilter.ByPriority(Priority.AMBER)) }
                )
                QuickFilterTile(
                    label = "Low",
                    active = state.activeFilter == QuickFilter.ByPriority(Priority.GREEN),
                    dotColor = colors.ragGreenDot,
                    testTag = "filter_low",
                    modifier = Modifier.weight(1.02f),
                    onClick = { onFilterChange(QuickFilter.ByPriority(Priority.GREEN)) }
                )
                QuickFilterTile(
                    label = "None",
                    active = state.activeFilter == QuickFilter.ByPriority(Priority.NONE),
                    dotColor = null,
                    testTag = "filter_none",
                    modifier = Modifier.weight(1.02f),
                    onClick = { onFilterChange(QuickFilter.ByPriority(Priority.NONE)) }
                )
                DisplayTriggerPill(
                    onClick = { showDisplaySheet = true }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!state.isLoaded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else if (!hasAnyContent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    BlankFirstLaunchEmptyState(
                        onCreateCategory = { showCreateCategoryDialog = true },
                        onAddTask = { onOpenQuickAdd(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 24.dp)
                    )
                }
            } else if ((activeLayout == TaskViewLayout.LIST && rows.isEmpty()) ||
                (activeLayout == TaskViewLayout.BOARD && boardColumns.all { it.tasks.isEmpty() } && hasAnyFilter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.subtleInk,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No matching tasks",
                            style = MaterialTheme.typography.titleMedium.copy(color = colors.ink)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try a different filter or search term.",
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                            textAlign = TextAlign.Center
                        )
                        if (hasAnyFilter) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = {
                                    onSearchChange("")
                                    onFilterChange(QuickFilter.All)
                                    onSetTaskDueFilter(TaskDueFilter.ALL)
                                },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, colors.pillBorder),
                                modifier = Modifier.testTag("home_clear_filters_button")
                            ) {
                                Text("Clear filters", color = colors.cobalt)
                            }
                        }
                    }
                }
            } else {
                AnimatedContent(
                    targetState = activeLayout,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                        } else {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    label = "homeTaskLayoutSwitch"
                ) { layout ->
                    if (layout == TaskViewLayout.BOARD) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            TaskBoardView(
                                columns = boardColumns,
                                grouping = activeGrouping,
                                sortOrder = activeSortOrder,
                                pendingCompletedIds = state.pendingCompletedIds,
                                showPriorityBadges = state.preferences.showPriorityBadges,
                                onTaskClick = onTaskClick,
                                onTaskCompleteToggle = onTaskCompleteToggle,
                                onAddTaskForColumn = { catId, prio, dueKey ->
                                    onOpenQuickAddWithDefaults(catId, prio, dueKey)
                                },
                                onMoveTaskToColumn = { task, targetColumn, insertBeforeTaskId ->
                                    when (activeGrouping) {
                                        TaskGrouping.CATEGORY -> {
                                            val destCatId = targetColumn.targetCategoryId
                                            if (activeSortOrder == TaskSortOrder.MANUAL) {
                                                val destTasks = state.activeTasks
                                                    .filter { it.task.categoryId == destCatId && it.task.id != task.id }
                                                    .map { it.task }
                                                    .sortedBy { it.sortOrder }
                                                    .toMutableList()
                                                val insertIdx = insertBeforeTaskId?.let { refId ->
                                                    destTasks.indexOfFirst { it.id == refId }.takeIf { it >= 0 }
                                                } ?: destTasks.size
                                                destTasks.add(insertIdx, task)
                                                onCommitTaskOrder(destCatId, destTasks)
                                            } else if (task.categoryId != destCatId) {
                                                onMoveTaskToCategory(task, destCatId, false)
                                            }
                                        }
                                        TaskGrouping.PRIORITY -> {
                                            targetColumn.targetPriority?.let { prio ->
                                                onUpdateTaskPriority(task, prio)
                                            }
                                        }
                                        TaskGrouping.DUE_DATE -> {
                                            val nextDate = if (targetColumn.clearsDueDate) null else targetColumn.targetDueDateKey
                                            onUpdateTaskDueDate(task, nextDate)
                                        }
                                    }
                                },
                                onCycleTaskPriority = onCycleTaskPriority,
                                onUpdateTaskPriority = onUpdateTaskPriority,
                                onDeleteTask = onDeleteTask,
                                onAddCategory = if (activeGrouping == TaskGrouping.CATEGORY && state.activeFilter !is QuickFilter.ByCategory) {
                                    { showCreateCategoryDialog = true }
                                } else null,
                                onMoveCategoryStep = { catId, delta ->
                                    onMoveCategoryUpDown(state.categories, catId, delta)
                                },
                                onOpenReorderSheet = { showReorderCategoriesSheet = true },
                                scrollToCategoryRequest = scrollToBoardCategoryRequest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(top = 6.dp)
                            )
                        }
                    } else {
                        var initialAnchorDone by remember { mutableStateOf(false) }
                        LaunchedEffect(state.isLoaded, hasAnyContent, rows.isNotEmpty()) {
                            if (!initialAnchorDone) {
                                listState.scrollToItem(0, 0)
                                initialAnchorDone = true
                            }
                        }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            listTopInRoot = coords.positionInRoot().y
                            listHeightPx = coords.size.height.toFloat().coerceAtLeast(1f)
                        },
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 6.dp,
                        bottom = 148.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = rows,
                        key = { _, row -> row.key }
                    ) { _, row ->
                        when (row) {
                            is HomeListRow.CategoryHeaderRow -> {
                                val isDragging = activeDrag?.key == row.key
                                val isDropHover = hoveredCategoryDropId == row.category.id &&
                                    activeDrag?.isCategory == false

                                val handleCategorySwipe: (SwipeAction) -> (() -> Unit)? = { action ->
                                    when (action) {
                                        SwipeAction.NONE, SwipeAction.COMPLETE -> null
                                        SwipeAction.MANAGE, SwipeAction.MOVE -> { { manageCategoryTarget = row.category } }
                                        SwipeAction.DELETE -> { { deleteCategoryTarget = row.category } }
                                    }
                                }

                                val showCatDropBefore = activeDrag?.isCategory == true &&
                                    activeDrag?.categoryId != row.category.id &&
                                    activeCategoryDropTarget?.categoryId == row.category.id &&
                                    activeCategoryDropTarget?.insertAfter == false
                                val showCatDropAfter = activeDrag?.isCategory == true &&
                                    activeDrag?.categoryId != row.category.id &&
                                    activeCategoryDropTarget?.categoryId == row.category.id &&
                                    activeCategoryDropTarget?.insertAfter == true
                                val catDropLineColor = colors.cobalt

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coords ->
                                            val top = coords.positionInRoot().y - listTopInRoot
                                            itemBounds[row.key] = top to (top + coords.size.height)
                                        }
                                        .zIndex(if (isDragging) 12f else if (showCatDropBefore || showCatDropAfter) 8f else 0f)
                                        .pointerInput(row.key) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { startOffset ->
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    activeDrag = ActiveDrag(
                                                        key = row.key,
                                                        isCategory = true,
                                                        categoryId = row.category.id
                                                    )
                                                    dragOffsetY = 0f
                                                    activeDropTarget = null
                                                    activeCategoryDropTarget = null
                                                    val top = itemBounds[row.key]?.first ?: 0f
                                                    dragFingerYInList = top + startOffset.y
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y
                                                    dragFingerYInList += dragAmount.y
                                                    currentUpdateDropTarget(dragFingerYInList)
                                                },
                                                onDragEnd = { currentFinishDrag() },
                                                onDragCancel = {
                                                    activeDrag = null
                                                    dragOffsetY = 0f
                                                    activeDropTarget = null
                                                    activeCategoryDropTarget = null
                                                }
                                            )
                                        }
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationY = dragOffsetY
                                                scaleX = 1.02f
                                                scaleY = 1.02f
                                            }
                                        }
                                        .drawWithContent {
                                            drawContent()
                                            if (showCatDropBefore || showCatDropAfter) {
                                                val barHeight = 3.dp.toPx()
                                                val gapHalf = 4.dp.toPx()
                                                val padX = 6.dp.toPx()
                                                val dotRadius = 3.5.dp.toPx()
                                                val centerY = if (showCatDropBefore) -gapHalf else size.height + gapHalf
                                                val barLeft = padX + dotRadius * 1.4f
                                                val barWidth = (size.width - barLeft - padX).coerceAtLeast(0f)
                                                drawCircle(
                                                    color = catDropLineColor,
                                                    radius = dotRadius,
                                                    center = Offset(padX + dotRadius * 0.5f, centerY)
                                                )
                                                drawRoundRect(
                                                    color = catDropLineColor,
                                                    topLeft = Offset(barLeft, centerY - barHeight / 2f),
                                                    size = Size(barWidth, barHeight),
                                                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                                                )
                                            }
                                        }
                                ) {
                                    SwipeActionContainer(
                                        shape = RoundedCornerShape(12.dp),
                                        enabled = activeDrag == null,
                                        leftSwipeSpec = swipeActionSpec(state.preferences.swipeLeftAction, colors, forCategory = true),
                                        onSwipeLeft = handleCategorySwipe(state.preferences.swipeLeftAction),
                                        rightSwipeSpec = swipeActionSpec(state.preferences.swipeRightAction, colors, forCategory = true),
                                        onSwipeRight = handleCategorySwipe(state.preferences.swipeRightAction),
                                        modifier = Modifier.testTag("category_header_${row.category.id}")
                                    ) {
                                        CategorySectionHeader(
                                            category = row.category,
                                            isDragging = isDragging,
                                            isDropHighlight = isDropHover,
                                            onAddTask = { onOpenQuickAdd(row.category.id) },
                                            onManageCategory = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                manageCategoryTarget = row.category
                                            },
                                            onRenameCategory = { renameCategoryTarget = row.category },
                                            onDeleteCategory = { deleteCategoryTarget = row.category },
                                            onMoveUp = if (row.index > 0) {
                                                { onMoveCategoryUpDown(state.categories, row.category.id, -1) }
                                            } else null,
                                            onMoveDown = if (row.index < row.totalCount - 1) {
                                                { onMoveCategoryUpDown(state.categories, row.category.id, 1) }
                                            } else null
                                        )
                                    }
                                }
                            }

                            is HomeListRow.UncategorisedHeaderRow -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = row.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.mutedInk
                                        )
                                    )
                                }
                            }

                            is HomeListRow.GroupHeaderRow -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(row.accentColor)
                                    )
                                    Text(
                                        text = row.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.ink
                                        )
                                    )
                                    Text(
                                        text = row.count.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = colors.mutedInk,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }

                            is HomeListRow.TaskRowItem -> {
                                val task = row.item.task
                                val isDragging = activeDrag?.key == row.key
                                val catTasks = remember(filteredTasks, row.categoryId) {
                                    filteredTasks
                                        .filter { it.task.categoryId == row.categoryId }
                                        .map { it.task }
                                        .sortedBy { it.sortOrder }
                                }

                                val handleTaskSwipe: (SwipeAction) -> (() -> Unit)? = { action ->
                                    when (action) {
                                        SwipeAction.NONE -> null
                                        SwipeAction.COMPLETE -> { { onTaskCompleteToggle(task) } }
                                        SwipeAction.MANAGE -> { { manageTaskTarget = row.item } }
                                        SwipeAction.MOVE -> { { taskPendingMoveDialog = task } }
                                        SwipeAction.DELETE -> { { onDeleteTask(row.item) } }
                                    }
                                }

                                val showDropBefore = hoveredTaskDropKey == row.key && !hoveredTaskInsertAfter &&
                                    activeDrag?.isCategory == false && activeDrag?.taskId != task.id
                                val showDropAfter = hoveredTaskDropKey == row.key && hoveredTaskInsertAfter &&
                                    activeDrag?.isCategory == false && activeDrag?.taskId != task.id

                                val dropLineColor = colors.cobalt
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coords ->
                                            val top = coords.positionInRoot().y - listTopInRoot
                                            itemBounds[row.key] = top to (top + coords.size.height)
                                        }
                                        .zIndex(if (isDragging) 12f else if (showDropBefore || showDropAfter) 8f else 0f)
                                        .pointerInput(row.key) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { startOffset ->
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    activeDrag = ActiveDrag(
                                                        key = row.key,
                                                        isCategory = false,
                                                        taskId = task.id,
                                                        categoryId = row.categoryId
                                                    )
                                                    dragOffsetY = 0f
                                                    activeDropTarget = null
                                                    val top = itemBounds[row.key]?.first ?: 0f
                                                    dragFingerYInList = top + startOffset.y
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y
                                                    dragFingerYInList += dragAmount.y
                                                    currentUpdateDropTarget(dragFingerYInList)
                                                },
                                                onDragEnd = { currentFinishDrag() },
                                                onDragCancel = {
                                                    activeDrag = null
                                                    dragOffsetY = 0f
                                                    activeDropTarget = null
                                                }
                                            )
                                        }
                                        .graphicsLayer {
                                            if (isDragging) translationY = dragOffsetY
                                        }
                                        .drawWithContent {
                                            drawContent()
                                            if (showDropBefore || showDropAfter) {
                                                val barHeight = 3.dp.toPx()
                                                val gapHalf = 4.dp.toPx()
                                                val padX = 6.dp.toPx()
                                                val dotRadius = 3.5.dp.toPx()
                                                val centerY = if (showDropBefore) -gapHalf else size.height + gapHalf
                                                val barLeft = padX + dotRadius * 1.4f
                                                val barWidth = (size.width - barLeft - padX).coerceAtLeast(0f)
                                                drawCircle(
                                                    color = dropLineColor,
                                                    radius = dotRadius,
                                                    center = Offset(padX + dotRadius * 0.5f, centerY)
                                                )
                                                drawRoundRect(
                                                    color = dropLineColor,
                                                    topLeft = Offset(barLeft, centerY - barHeight / 2f),
                                                    size = Size(barWidth, barHeight),
                                                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                                                )
                                            }
                                        }
                                ) {
                                    SwipeActionContainer(
                                        shape = RoundedCornerShape(16.dp),
                                        enabled = activeDrag == null,
                                        leftSwipeSpec = swipeActionSpec(state.preferences.swipeLeftAction, colors),
                                        onSwipeLeft = handleTaskSwipe(state.preferences.swipeLeftAction),
                                        rightSwipeSpec = swipeActionSpec(state.preferences.swipeRightAction, colors),
                                        onSwipeRight = handleTaskSwipe(state.preferences.swipeRightAction)
                                    ) {
                                        PastelTaskRow(
                                            task = task,
                                            subTasks = row.item.subTasks,
                                            showPriorityBadge = true,
                                            pendingCompleted = state.pendingCompletedIds.contains(task.id),
                                            isDragging = isDragging,
                                            onCheckToggle = { onTaskCompleteToggle(task) },
                                            onClick = { onTaskClick(task.id) },
                                            onMoveUp = if (row.indexInCat > 0) {
                                                { onMoveTaskUpDown(row.categoryId, catTasks, task.id, -1) }
                                            } else null,
                                            onMoveDown = if (row.indexInCat < row.totalInCat - 1) {
                                                { onMoveTaskUpDown(row.categoryId, catTasks, task.id, 1) }
                                            } else null,
                                            onOpenMoveDialog = if (state.categories.isNotEmpty()) {
                                                { taskPendingMoveDialog = task }
                                            } else null,
                                            onDurationClick = if (task.dueTime.isNullOrBlank() && !task.isCompleted) {
                                                { taskPendingDurationDialog = task }
                                            } else null,
                                            onPlanItClick = if (task.dueTime.isNullOrBlank() && !task.isCompleted) {
                                                { onPlanItClick(task) }
                                            } else null
                                        )
                                    }
                                }
                            }

                            is HomeListRow.EmptyCategoryDropSlot -> {
                                val highlighted = hoveredCategoryDropId == row.categoryId
                                EmptyCategoryDropZone(
                                    highlighted = highlighted,
                                    onTapAdd = { onOpenQuickAdd(row.categoryId) },
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        val top = coords.positionInRoot().y - listTopInRoot
                                        itemBounds[row.key] = top to (top + coords.size.height)
                                    }
                                )
                            }

                            is HomeListRow.CategorySpacer -> {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }

                    item(key = "add_category_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            OutlinedButton(
                                onClick = { showCreateCategoryDialog = true },
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, colors.pillBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.card,
                                    contentColor = colors.cobalt
                                ),
                                modifier = Modifier.testTag("home_add_category_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("New category")
                            }
                        }
                    }
                }
                    }
                }
            }
        }
    }

    if (showDisplaySheet) {
        TaskDisplayBottomSheet(
            layout = activeLayout,
            grouping = activeGrouping,
            sortOrder = activeSortOrder,
            dueFilter = activeDueFilter,
            hasCustomSettings = state.preferences.hasCustomDisplaySettings,
            onSelectLayout = onSetTaskViewLayout,
            onSelectGrouping = onSetTaskGrouping,
            onSelectSortOrder = onSetTaskSortOrder,
            onSelectDueFilter = onSetTaskDueFilter,
            onResetDefaults = {
                onResetDisplaySettings()
            },
            onDismiss = { showDisplaySheet = false },
            onOpenReorderCategories = if (activeLayout == TaskViewLayout.BOARD &&
                activeGrouping == TaskGrouping.CATEGORY &&
                state.categories.isNotEmpty()
            ) {
                {
                    showDisplaySheet = false
                    showReorderCategoriesSheet = true
                }
            } else null
        )
    }

    if (showReorderCategoriesSheet) {
        ReorderCategoriesBottomSheet(
            categories = state.categories,
            onCommitOrder = onReorderCategories,
            onJumpToCategory = { cat ->
                showReorderCategoriesSheet = false
                scrollNonce++
                scrollToBoardCategoryRequest = cat.id to scrollNonce
            },
            onDismiss = { showReorderCategoriesSheet = false },
            onEditCategory = { cat ->
                renameCategoryTarget = cat
            }
        )
    }

    if (showCreateCategoryDialog) {
        CreateCategoryDialog(
            onDismiss = { showCreateCategoryDialog = false },
            onCreate = { name ->
                onCreateCategory(name)
                showCreateCategoryDialog = false
            },
            onSaveWithStyle = if (onCreateCategoryWithStyle != null) {
                { name, colorHex, iconName ->
                    onCreateCategoryWithStyle(name, colorHex, iconName)
                    showCreateCategoryDialog = false
                }
            } else null
        )
    }

    manageCategoryTarget?.let { cat ->
        val idx = state.categories.indexOfFirst { it.id == cat.id }
        val canMoveUp = idx > 0
        val canMoveDown = idx >= 0 && idx < state.categories.size - 1
        ManageCategoryDialog(
            category = cat,
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            onDismiss = { manageCategoryTarget = null },
            onRename = {
                manageCategoryTarget = null
                renameCategoryTarget = cat
            },
            onMoveUp = {
                manageCategoryTarget = null
                onMoveCategoryUpDown(state.categories, cat.id, -1)
            },
            onMoveDown = {
                manageCategoryTarget = null
                onMoveCategoryUpDown(state.categories, cat.id, 1)
            },
            onDelete = {
                manageCategoryTarget = null
                deleteCategoryTarget = cat
            }
        )
    }

    renameCategoryTarget?.let { cat ->
        CreateCategoryDialog(
            initialName = cat.name,
            initialColorHex = cat.colorHex,
            initialIconName = cat.iconName,
            title = "Edit category",
            confirmLabel = "Save",
            onDismiss = { renameCategoryTarget = null },
            onCreate = { name ->
                onRenameCategory(cat, name)
                renameCategoryTarget = null
            },
            onSaveWithStyle = if (onUpdateCategoryStyle != null) {
                { name, colorHex, iconName ->
                    onUpdateCategoryStyle(cat, name, colorHex, iconName)
                    renameCategoryTarget = null
                }
            } else null
        )
    }

    deleteCategoryTarget?.let { cat ->
        val taskCount = state.activeTasks.count { it.task.categoryId == cat.id }
        val otherCategories = state.categories.filter { it.id != cat.id }
        DeleteCategoryDialog(
            category = cat,
            taskCount = taskCount,
            otherCategories = otherCategories,
            onDismiss = { deleteCategoryTarget = null },
            onMoveTasksAndDelete = { targetCategoryId ->
                onDeleteCategoryMoveTasks(cat.id, targetCategoryId)
                deleteCategoryTarget = null
            },
            onDeleteEmptyCategory = {
                onDeleteCategoryWithTasks(cat.id)
                deleteCategoryTarget = null
            }
        )
    }

    manageTaskTarget?.let { item ->
        ManageTaskDialog(
            task = item.task,
            canMoveCategory = state.categories.isNotEmpty(),
            onDismiss = { manageTaskTarget = null },
            onOpenDetails = {
                manageTaskTarget = null
                onTaskClick(item.task.id)
            },
            onComplete = {
                manageTaskTarget = null
                onTaskCompleteToggle(item.task)
            },
            onMove = {
                manageTaskTarget = null
                taskPendingMoveDialog = item.task
            },
            onChangePriority = {
                manageTaskTarget = null
                taskPendingPriorityDialog = item.task
            },
            onDelete = {
                manageTaskTarget = null
                onDeleteTask(item)
            }
        )
    }

    taskPendingMoveDialog?.let { task ->
        MoveTaskCategoryDialog(
            task = task,
            categories = state.categories,
            onDismiss = { taskPendingMoveDialog = null },
            onSelectCategory = { targetId ->
                onMoveTaskToCategory(task, targetId, false)
                taskPendingMoveDialog = null
            }
        )
    }

    taskPendingPriorityDialog?.let { task ->
        ChangePriorityDialog(
            task = task,
            onDismiss = { taskPendingPriorityDialog = null },
            onSelectPriority = { priority ->
                onUpdateTaskPriority(task, priority)
                taskPendingPriorityDialog = null
            }
        )
    }

    taskPendingDurationDialog?.let { task ->
        AlertDialog(
            onDismissRequest = { taskPendingDurationDialog = null },
            containerColor = colors.card,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Duration",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    ScheduleConfig.DURATION_PRESETS.forEach { preset ->
                        val selected = task.safeDurationMinutes == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.cobalt.copy(alpha = 0.14f) else colors.canvas,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.cobalt else colors.pillBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateTaskDuration(task, preset)
                                    taskPendingDurationDialog = null
                                }
                                .testTag("home_duration_option_$preset")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = ScheduleConfig.formatDuration(preset),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (selected) colors.cobalt else colors.ink,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = colors.cobalt,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { taskPendingDurationDialog = null }) {
                    Text("Close", color = colors.mutedInk)
                }
            }
        )
    }
}

@Composable
private fun SearchPillBar(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    CalmGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.mutedInk,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search tasks…",
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.subtleInk)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.cobalt),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("home_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("home_search_clear")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFilterTile(
    label: String,
    active: Boolean,
    dotColor: Color?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val bg by animateColorAsState(if (active) colors.cobalt else colors.card, tween(180), label = "filterBg")
    val fg by animateColorAsState(if (active) Color.White else colors.ink, tween(180), label = "filterFg")

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = colors.cobalt),
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (active) null else BorderStroke(1.dp, colors.pillBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (active) Color.White else dotColor)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = fg,
                    fontSize = 11.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun DisplayTriggerPill(
    onClick: () -> Unit
) {
    val colors = SixtyTheme.colors

    CalmGlassSurface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = colors.cobalt),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("home_display_button"),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Display options",
                tint = colors.ink,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CategorySectionHeader(
    category: CategoryEntity,
    isDragging: Boolean,
    isDropHighlight: Boolean,
    onAddTask: () -> Unit,
    onManageCategory: () -> Unit,
    onRenameCategory: () -> Unit,
    onDeleteCategory: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val a11yActions = remember(onManageCategory, onRenameCategory, onMoveUp, onMoveDown, onDeleteCategory) {
        buildList {
            add(CustomAccessibilityAction("Manage category") { onManageCategory(); true })
            add(CustomAccessibilityAction("Rename category") { onRenameCategory(); true })
            if (onMoveUp != null) add(CustomAccessibilityAction("Move category up") { onMoveUp(); true })
            if (onMoveDown != null) add(CustomAccessibilityAction("Move category down") { onMoveDown(); true })
            add(CustomAccessibilityAction("Delete category") { onDeleteCategory(); true })
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isDragging -> colors.card
                    isDropHighlight -> colors.cobalt.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (isDragging) Modifier.border(1.dp, colors.cobalt, RoundedCornerShape(12.dp))
                else Modifier
            )
            .padding(start = 2.dp, end = 0.dp, top = 4.dp, bottom = 4.dp)
            .semantics {
                if (a11yActions.isNotEmpty()) customActions = a11yActions
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = "Drag to reorder ${category.name}",
                tint = if (isDragging) colors.cobalt else colors.subtleInk,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            if (!category.colorHex.isNullOrBlank() || !category.iconName.isNullOrBlank()) {
                val tagColor = parseCategoryColor(category.colorHex, colors.cobalt)
                if (!category.iconName.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(tagColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIconVector(category.iconOption),
                            contentDescription = null,
                            tint = tagColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tagColor)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.5.sp,
                    color = if (isDropHighlight || isDragging) colors.cobalt else colors.ink
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onAddTask,
            modifier = Modifier.testTag("add_task_in_${category.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add task to ${category.name}",
                tint = colors.mutedInk,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ManageCategoryDialog(
    category: CategoryEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = SixtyTheme.colors
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Text(
                    text = "Manage category",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                )

                ManageCategoryOptionRow(
                    icon = Icons.Outlined.Edit,
                    label = "Rename",
                    tint = colors.ink,
                    testTag = "manage_category_rename",
                    onClick = onRename
                )
                if (canMoveUp) {
                    ManageCategoryOptionRow(
                        icon = Icons.Rounded.ArrowUpward,
                        label = "Move up",
                        tint = colors.ink,
                        testTag = "manage_category_move_up",
                        onClick = onMoveUp
                    )
                }
                if (canMoveDown) {
                    ManageCategoryOptionRow(
                        icon = Icons.Rounded.ArrowDownward,
                        label = "Move down",
                        tint = colors.ink,
                        testTag = "manage_category_move_down",
                        onClick = onMoveDown
                    )
                }
                ManageCategoryOptionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Delete",
                    tint = colors.ragRedDot,
                    testTag = "manage_category_delete",
                    onClick = onDelete
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = colors.mutedInk)
                    }
                }
            }
        }
    }
}

@Composable
fun ManageTaskDialog(
    task: TaskEntity,
    canMoveCategory: Boolean,
    onDismiss: () -> Unit,
    onOpenDetails: () -> Unit,
    onComplete: () -> Unit,
    onMove: () -> Unit,
    onChangePriority: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = SixtyTheme.colors
    val currentPriority = task.priorityEnum
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Text(
                    text = "Manage task",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                )

                ManageCategoryOptionRow(
                    icon = Icons.Outlined.Edit,
                    label = "Open details",
                    tint = colors.ink,
                    testTag = "manage_task_open",
                    onClick = onOpenDetails
                )
                ManageCategoryOptionRow(
                    icon = Icons.Rounded.Check,
                    label = "Complete",
                    tint = colors.ragGreenDot,
                    testTag = "manage_task_complete",
                    onClick = onComplete
                )
                if (canMoveCategory) {
                    ManageCategoryOptionRow(
                        icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                        label = "Move to category",
                        tint = colors.cobalt,
                        testTag = "manage_task_move",
                        onClick = onMove
                    )
                }
                ManageCategoryOptionRow(
                    icon = Icons.Outlined.Flag,
                    label = "Change priority",
                    tint = colors.ink,
                    testTag = "manage_task_priority",
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (currentPriority != Priority.NONE) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.dotFor(currentPriority))
                                )
                            }
                            Text(
                                text = currentPriority.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.mutedInk,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    },
                    onClick = onChangePriority
                )
                ManageCategoryOptionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Delete",
                    tint = colors.ragRedDot,
                    testTag = "manage_task_delete",
                    onClick = onDelete
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = colors.mutedInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageCategoryOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = tint,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.weight(1f)
            )
            trailingContent?.invoke()
        }
    }
}

@Composable
private fun EmptyCategoryDropZone(
    highlighted: Boolean,
    onTapAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val strokeColor = if (highlighted) colors.cobalt else colors.subtleInk.copy(alpha = 0.7f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlighted) colors.cobalt.copy(alpha = 0.1f) else colors.card.copy(alpha = 0.55f))
            .clickable(onClick = onTapAdd),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = strokeColor,
                cornerRadius = CornerRadius(14.dp.toPx()),
                style = Stroke(
                    width = if (highlighted) 2.dp.toPx() else 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
            )
        }
        Text(
            text = if (highlighted) "Drop task here" else "Empty — tap + or drag a task here",
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (highlighted) colors.cobalt else colors.mutedInk,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal
            )
        )
    }
}

@Composable
private fun BlankFirstLaunchEmptyState(
    onCreateCategory: () -> Unit,
    onAddTask: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Start with your first task",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = colors.ink
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Create a category and add tasks color-coded by priority — Red, Amber, or Green.",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = colors.mutedInk
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onCreateCategory,
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.testTag("empty_create_category_button")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create category", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onAddTask,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, colors.pillBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.card,
                    contentColor = colors.ink
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier.testTag("empty_add_task_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add task", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun DailyProgressSummaryCard(
    completedToday: Int,
    totalToday: Int,
    progressFraction: Float,
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val pct = (progressFraction * 100f).toInt().coerceIn(0, 100)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_daily_progress_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.pillBorder),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (totalToday > 0) {
                        "$completedToday of $totalToday done today ($pct%)"
                    } else {
                        "$completedToday done today"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    )
                )
                if (streakDays > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.cobalt.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("home_streak_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = colors.ragAmberDot,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${streakDays}d streak",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.cobalt,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }
            if (totalToday > 0) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = if (progressFraction >= 1f) colors.teal else colors.cobalt,
                    trackColor = colors.pillBorder.copy(alpha = 0.55f),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .testTag("home_daily_progress_bar")
                )
            }
        }
    }
}

@Composable
fun CreateCategoryDialog(
    initialName: String = "",
    initialColorHex: String? = null,
    initialIconName: String? = null,
    title: String = "New category",
    confirmLabel: String = "Create",
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    onSaveWithStyle: ((String, String?, String?) -> Unit)? = null
) {
    val colors = SixtyTheme.colors
    var name by remember(initialName) { mutableStateOf(initialName) }
    var selectedColorHex by remember(initialColorHex) { mutableStateOf(initialColorHex) }
    var selectedIconName by remember(initialIconName) { mutableStateOf(initialIconName) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = colors.ink,
                        fontWeight = FontWeight.Bold
                    )
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    placeholder = { Text("e.g. Work, Personal, Errands") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                if (onSaveWithStyle != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Color dot",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.canvas)
                                    .border(
                                        width = if (selectedColorHex == null) 2.dp else 1.dp,
                                        color = if (selectedColorHex == null) colors.cobalt else colors.pillBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorHex = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "No color",
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            CategoryTagPalette.hexOptions.forEach { hex ->
                                val swatch = parseCategoryColor(hex, colors.cobalt)
                                val selected = selectedColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.5.dp else 0.dp,
                                            color = if (selected) colors.ink else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected color",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Icon",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selectedIconName == null) colors.cobalt.copy(alpha = 0.14f) else colors.canvas)
                                    .border(
                                        width = 1.dp,
                                        color = if (selectedIconName == null) colors.cobalt else colors.pillBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedIconName = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "No icon",
                                    tint = if (selectedIconName == null) colors.cobalt else colors.mutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            CategoryIconOption.entries.forEach { option ->
                                val selected = selectedIconName == option.dbValue
                                val tint = if (selected) {
                                    parseCategoryColor(selectedColorHex, colors.cobalt)
                                } else {
                                    colors.mutedInk
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) tint.copy(alpha = 0.16f) else colors.canvas)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) tint else colors.pillBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedIconName = option.dbValue },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIconVector(option),
                                        contentDescription = option.label,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = colors.mutedInk)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val trimmed = name.trim()
                                if (onSaveWithStyle != null) {
                                    onSaveWithStyle(trimmed, selectedColorHex, selectedIconName)
                                } else {
                                    onCreate(trimmed)
                                }
                            }
                        },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                        modifier = Modifier.testTag("category_confirm_button")
                    ) {
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteCategoryDialog(
    category: CategoryEntity,
    taskCount: Int,
    otherCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onMoveTasksAndDelete: (String?) -> Unit,
    onDeleteEmptyCategory: () -> Unit
) {
    val colors = SixtyTheme.colors
    var selectedTargetId by remember(category.id, otherCategories) {
        mutableStateOf<String?>(otherCategories.firstOrNull()?.id)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .testTag("delete_category_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Delete \"${category.name}\"?",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = colors.ink,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = if (taskCount == 0) {
                        "This empty category will be removed."
                    } else {
                        "This category has $taskCount active task${if (taskCount == 1) "" else "s"}. Assign them to a different category below, or delete this category and move them to Unassigned."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.mutedInk)
                )
                if (taskCount > 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        otherCategories.forEach { other ->
                            val selected = selectedTargetId == other.id
                            val dotColor = parseCategoryColor(other.colorHex, colors.cobalt)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.cobalt.copy(alpha = 0.14f) else colors.canvas,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.cobalt else colors.pillBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { selectedTargetId = other.id }
                                    .testTag("delete_category_option_${other.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Text(
                                            text = other.name,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = if (selected) colors.cobalt else colors.ink,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = colors.cobalt,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val unassignedSelected = selectedTargetId == null
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (unassignedSelected) colors.cobalt.copy(alpha = 0.14f) else colors.canvas,
                            border = BorderStroke(
                                width = if (unassignedSelected) 1.5.dp else 1.dp,
                                color = if (unassignedSelected) colors.cobalt else colors.pillBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { selectedTargetId = null }
                                .testTag("delete_category_option_unassigned")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Unassigned",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = if (unassignedSelected) colors.cobalt else colors.ink,
                                            fontWeight = if (unassignedSelected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = "Keep tasks without a category",
                                        style = MaterialTheme.typography.labelSmall.copy(color = colors.mutedInk)
                                    )
                                }
                                if (unassignedSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = colors.cobalt,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = colors.mutedInk)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (taskCount > 0) {
                        Button(
                            onClick = { onMoveTasksAndDelete(selectedTargetId) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedTargetId == null) colors.ragRedDot else colors.cobalt,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("delete_category_confirm_move_button")
                        ) {
                            Text(if (selectedTargetId == null) "Delete & unassign" else "Move & delete")
                        }
                    } else {
                        Button(
                            onClick = onDeleteEmptyCategory,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.ragRedDot,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("delete_category_confirm_button")
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoveTaskCategoryDialog(
    task: TaskEntity,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSelectCategory: (String?) -> Unit
) {
    val colors = SixtyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.ink,
        shape = RoundedCornerShape(24.dp),
        title = { Text(text = "Move to category", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.forEach { cat ->
                    val selected = task.categoryId == cat.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.cobalt.copy(alpha = 0.14f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCategory(cat.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (selected) colors.cobalt else colors.ink,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (task.categoryId == null) colors.cobalt.copy(alpha = 0.14f) else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCategory(null) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Unassigned",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = if (task.categoryId == null) colors.cobalt else colors.mutedInk
                            )
                        )
                        if (task.categoryId == null) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ChangePriorityDialog(
    task: TaskEntity,
    onDismiss: () -> Unit,
    onSelectPriority: (Priority) -> Unit
) {
    val colors = SixtyTheme.colors
    val haptics = LocalHapticFeedback.current
    val priorities = listOf(Priority.RED, Priority.AMBER, Priority.GREEN, Priority.NONE)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.ink,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = "Change priority",
                    style = MaterialTheme.typography.titleLarge.copy(color = colors.ink)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                priorities.forEach { priority ->
                    val selected = task.priorityEnum == priority
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.cobalt.copy(alpha = 0.14f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPriority(priority)
                            }
                            .testTag("priority_option_${priority.dbValue}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (priority == Priority.NONE) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, colors.mutedInk.copy(alpha = 0.6f), CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(colors.dotFor(priority))
                                )
                            }
                            Text(
                                text = priority.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (selected) colors.cobalt else colors.ink,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.cobalt,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun HomeJournalPromptCard(
    hasEntryToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.24f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_journal_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.cobalt.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.cobalt,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Gratitude Journal",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                )
                Text(
                    text = if (hasEntryToday) {
                        "Saved today • Tap to view your word picture"
                    } else {
                        "Add 2 things you're thankful for today"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open Gratitude Journal",
                tint = colors.mutedInk,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
