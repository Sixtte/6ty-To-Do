package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.TaskEntity
import com.example.data.TaskGrouping
import com.example.data.TaskSortOrder
import com.example.data.TaskWithSubTasks
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.delay

private data class BoardDragState(
    val taskWithSubTasks: TaskWithSubTasks,
    val sourceColumnId: String,
    val grabOffsetInCard: Offset,
    val pointerInRoot: Offset,
    val cardWidthPx: Float,
    val hoveredColumnId: String? = null,
    val hoveredTaskId: String? = null,
    val insertAfter: Boolean = false
)

@Composable
fun TaskBoardView(
    columns: List<BoardColumnData>,
    grouping: TaskGrouping,
    sortOrder: TaskSortOrder,
    pendingCompletedIds: Set<String>,
    showPriorityBadges: Boolean,
    onTaskClick: (String) -> Unit,
    onTaskCompleteToggle: (TaskEntity) -> Unit,
    onAddTaskForColumn: (categoryId: String?, priority: Priority?, dueDateKey: String?) -> Unit,
    onMoveTaskToColumn: (task: TaskEntity, targetColumn: BoardColumnData, insertBeforeTaskId: String?) -> Unit,
    onCycleTaskPriority: (TaskEntity) -> Unit,
    onDeleteTask: (TaskWithSubTasks) -> Unit,
    modifier: Modifier = Modifier,
    onUpdateTaskPriority: (TaskEntity, Priority) -> Unit = { _, _ -> },
    onAddCategory: (() -> Unit)? = null,
    onMoveCategoryStep: ((categoryId: String, delta: Int) -> Unit)? = null,
    onOpenReorderSheet: (() -> Unit)? = null,
    scrollToCategoryRequest: Pair<String, Int>? = null
) {
    val colors = SixtyTheme.colors
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val horizontalScrollState = rememberScrollState()

    val columnBounds = remember { mutableStateMapOf<String, Rect>() }
    val cardBounds = remember { mutableStateMapOf<String, Pair<String, Rect>>() } // taskId -> (colId, bounds)
    val columnListStates = remember { mutableMapOf<String, LazyListState>() }

    var rootBounds by remember { mutableStateOf(Rect.Zero) }
    var dragState by remember { mutableStateOf<BoardDragState?>(null) }
    var moveDialogTask by remember { mutableStateOf<TaskWithSubTasks?>(null) }
    var priorityDialogTask by remember { mutableStateOf<TaskWithSubTasks?>(null) }

    LaunchedEffect(scrollToCategoryRequest) {
        val targetCatId = scrollToCategoryRequest?.first ?: return@LaunchedEffect
        val colId = "cat_$targetCatId"
        val rect = columnBounds[colId] ?: return@LaunchedEffect
        val targetScroll = (horizontalScrollState.value + (rect.left - rootBounds.left) - with(density) { 16.dp.toPx() })
            .toInt()
            .coerceIn(0, horizontalScrollState.maxValue)
        horizontalScrollState.animateScrollTo(targetScroll)
    }

    val currentColumns by rememberUpdatedState(columns)
    val currentGrouping by rememberUpdatedState(grouping)

    LaunchedEffect(columns) {
        val validColIds = columns.map { it.id }.toSet()
        columnBounds.keys.retainAll(validColIds)
        val validTaskIds = columns.flatMap { it.tasks }.map { it.task.id }.toSet()
        cardBounds.keys.retainAll(validTaskIds)
    }

    fun resolveHover(pointer: Offset, draggedTaskId: String): Triple<String?, String?, Boolean> {
        val cols = currentColumns
        val hoveredCol = cols.firstOrNull { col ->
            val b = columnBounds[col.id]
            b != null && pointer.x in b.left..b.right
        } ?: cols.minByOrNull { col ->
            val b = columnBounds[col.id] ?: return@minByOrNull Float.MAX_VALUE
            kotlin.math.abs(pointer.x - b.center.x)
        } ?: return Triple(null, null, false)

        if (currentGrouping != TaskGrouping.CATEGORY || sortOrder != TaskSortOrder.MANUAL) {
            return Triple(hoveredCol.id, null, false)
        }

        val candidates = hoveredCol.tasks
            .filter { it.task.id != draggedTaskId }
            .mapNotNull { tws ->
                val entry = cardBounds[tws.task.id] ?: return@mapNotNull null
                if (entry.first != hoveredCol.id) return@mapNotNull null
                tws.task.id to entry.second
            }
        if (candidates.isEmpty()) {
            return Triple(hoveredCol.id, null, false)
        }
        val nearest = candidates.minByOrNull { (_, rect) ->
            kotlin.math.abs(pointer.y - rect.center.y)
        } ?: return Triple(hoveredCol.id, null, false)
        return Triple(hoveredCol.id, nearest.first, pointer.y > nearest.second.center.y)
    }

    // Horizontal & vertical edge auto-scroll loop while dragging a task
    LaunchedEffect(dragState != null) {
        if (dragState == null) return@LaunchedEffect
        val hEdgePx = with(density) { 64.dp.toPx() }
        val vEdgePx = with(density) { 72.dp.toPx() }
        while (true) {
            val activeTask = dragState ?: break
            val p = activeTask.pointerInRoot
            var changed = false

            val hSpeed = when {
                p.x < rootBounds.left + hEdgePx -> {
                    val ratio = ((rootBounds.left + hEdgePx - p.x) / hEdgePx).coerceIn(0f, 1f)
                    -18f * ratio
                }
                p.x > rootBounds.right - hEdgePx -> {
                    val ratio = ((p.x - (rootBounds.right - hEdgePx)) / hEdgePx).coerceIn(0f, 1f)
                    18f * ratio
                }
                else -> 0f
            }
            if (hSpeed != 0f && horizontalScrollState.scrollBy(hSpeed) != 0f) {
                changed = true
            }

            val hColId = activeTask.hoveredColumnId
            val colState = hColId?.let { columnListStates[it] }
            val colRect = hColId?.let { columnBounds[it] }
            if (colState != null && colRect != null) {
                val vSpeed = when {
                    p.y < colRect.top + vEdgePx -> {
                        val ratio = ((colRect.top + vEdgePx - p.y) / vEdgePx).coerceIn(0f, 1f)
                        -14f * ratio
                    }
                    p.y > colRect.bottom - vEdgePx -> {
                        val ratio = ((p.y - (colRect.bottom - vEdgePx)) / vEdgePx).coerceIn(0f, 1f)
                        14f * ratio
                    }
                    else -> 0f
                }
                if (vSpeed != 0f && colState.scrollBy(vSpeed) != 0f) {
                    changed = true
                }
            }

            if (changed) {
                val (colId, insertId, after) = resolveHover(p, activeTask.taskWithSubTasks.task.id)
                dragState = dragState?.copy(
                    hoveredColumnId = colId,
                    hoveredTaskId = insertId,
                    insertAfter = after
                )
            }
            delay(16)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootBounds = it.boundsInRoot() }
            .testTag("board_view_root")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp
            val columnWidth = if (isExpanded) {
                312.dp
            } else {
                (maxWidth * 0.82f).coerceIn(256.dp, 340.dp)
            }

            val reorderableCategoryIds = remember(columns, grouping) {
                if (grouping == TaskGrouping.CATEGORY) {
                    columns.filter { it.isCategoryColumn && !it.isUncategorizedColumn && it.targetCategoryId != null }
                        .mapNotNull { it.targetCategoryId }
                } else {
                    emptyList()
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(
                        state = horizontalScrollState,
                        enabled = dragState == null
                    )
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                columns.forEach { column ->
                    val listState = columnListStates.getOrPut(column.id) {
                        LazyListState()
                    }
                    val isHoveredCol = dragState?.hoveredColumnId == column.id &&
                        dragState?.sourceColumnId != column.id
                    val isSameHoveredCol = dragState?.hoveredColumnId == column.id
                    val catId = column.targetCategoryId
                    val catIdx = if (catId != null && grouping == TaskGrouping.CATEGORY && !column.isUncategorizedColumn) {
                        reorderableCategoryIds.indexOf(catId)
                    } else {
                        -1
                    }
                    val isReorderableCategory = catIdx >= 0

                    BoardColumnCard(
                        column = column,
                        listState = listState,
                        isDropHighlighted = isHoveredCol,
                        canMoveCategoryLeft = isReorderableCategory && catIdx > 0 && onMoveCategoryStep != null,
                        canMoveCategoryRight = isReorderableCategory && catIdx in 0 until reorderableCategoryIds.lastIndex && onMoveCategoryStep != null,
                        canOpenReorderSheet = isReorderableCategory && reorderableCategoryIds.isNotEmpty() && onOpenReorderSheet != null,
                        onMoveCategoryLeft = if (catId != null && onMoveCategoryStep != null) {
                            { onMoveCategoryStep(catId, -1) }
                        } else null,
                        onMoveCategoryRight = if (catId != null && onMoveCategoryStep != null) {
                            { onMoveCategoryStep(catId, 1) }
                        } else null,
                        onOpenReorderSheetClick = onOpenReorderSheet,
                        draggedTaskId = dragState?.taskWithSubTasks?.task?.id,
                        insertTargetTaskId = if (isSameHoveredCol) dragState?.hoveredTaskId else null,
                        insertAfter = dragState?.insertAfter == true,
                        pendingCompletedIds = pendingCompletedIds,
                        showPriorityBadges = showPriorityBadges,
                        onTaskClick = onTaskClick,
                        onTaskCompleteToggle = onTaskCompleteToggle,
                        onAddTask = {
                            onAddTaskForColumn(
                                column.targetCategoryId,
                                column.targetPriority,
                                column.targetDueDateKey
                            )
                        },
                        onRequestMoveDialog = { tws -> moveDialogTask = tws },
                        onRequestPriorityDialog = { tws -> priorityDialogTask = tws },
                        onDeleteTask = onDeleteTask,
                        onColumnPositioned = { rect -> columnBounds[column.id] = rect },
                        onCardPositioned = { taskId, rect -> cardBounds[taskId] = column.id to rect },
                        onStartDrag = { tws, grabOffset, pointerRoot, widthPx ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val (colId, insertId, after) = resolveHover(pointerRoot, tws.task.id)
                            dragState = BoardDragState(
                                taskWithSubTasks = tws,
                                sourceColumnId = column.id,
                                grabOffsetInCard = grabOffset,
                                pointerInRoot = pointerRoot,
                                cardWidthPx = widthPx,
                                hoveredColumnId = colId ?: column.id,
                                hoveredTaskId = insertId,
                                insertAfter = after
                            )
                        },
                        onDragMove = { delta ->
                            val current = dragState ?: return@BoardColumnCard
                            val nextPointer = current.pointerInRoot + delta
                            val (colId, insertId, after) = resolveHover(nextPointer, current.taskWithSubTasks.task.id)
                            if (colId != null && colId != current.hoveredColumnId) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            dragState = current.copy(
                                pointerInRoot = nextPointer,
                                hoveredColumnId = colId,
                                hoveredTaskId = insertId,
                                insertAfter = after
                            )
                        },
                        onDragEnd = {
                            val current = dragState
                            dragState = null
                            if (current != null) {
                                val targetCol = currentColumns.firstOrNull { it.id == current.hoveredColumnId }
                                if (targetCol != null) {
                                    val beforeId = when {
                                        current.hoveredTaskId == null -> null
                                        !current.insertAfter -> current.hoveredTaskId
                                        else -> {
                                            val siblings = targetCol.tasks
                                                .map { it.task.id }
                                                .filter { it != current.taskWithSubTasks.task.id }
                                            val idx = siblings.indexOf(current.hoveredTaskId)
                                            if (idx >= 0 && idx + 1 < siblings.size) siblings[idx + 1] else null
                                        }
                                    }
                                    onMoveTaskToColumn(current.taskWithSubTasks.task, targetCol, beforeId)
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        },
                        onDragCancel = { dragState = null },
                        modifier = Modifier
                            .width(columnWidth)
                            .fillMaxHeight()
                    )
                }

                if (grouping == TaskGrouping.CATEGORY && onAddCategory != null) {
                    AddCategoryBoardButton(
                        onClick = onAddCategory,
                        modifier = Modifier
                            .width(100.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // Unclipped root-level floating drag card overlay
        dragState?.let { active ->
            val topLeftX = (active.pointerInRoot.x - rootBounds.left - active.grabOffsetInCard.x)
            val topLeftY = (active.pointerInRoot.y - rootBounds.top - active.grabOffsetInCard.y)
            val widthDp = with(density) { active.cardWidthPx.toDp().coerceAtLeast(200.dp) }
            Box(
                modifier = Modifier
                    .zIndex(50f)
                    .width(widthDp)
                    .graphicsLayer {
                        translationX = topLeftX
                        translationY = topLeftY
                        scaleX = 1.04f
                        scaleY = 1.04f
                        shadowElevation = with(density) { 12.dp.toPx() }
                    }
            ) {
                BoardTaskCardVisual(
                    item = active.taskWithSubTasks,
                    pendingCompleted = pendingCompletedIds.contains(active.taskWithSubTasks.task.id),
                    showPriorityBadge = showPriorityBadges,
                    isDragging = true,
                    onCheckToggle = {},
                    onClick = {},
                    onOpenMoveDialog = {},
                    onOpenPriorityDialog = {},
                    onDelete = {}
                )
            }
        }
    }

    moveDialogTask?.let { taskWithSubs ->
        MoveTaskColumnDialog(
            taskTitle = taskWithSubs.task.title,
            grouping = grouping,
            columns = columns,
            item = taskWithSubs,
            onSelectColumn = { target ->
                moveDialogTask = null
                onMoveTaskToColumn(taskWithSubs.task, target, null)
            },
            onDismiss = { moveDialogTask = null }
        )
    }

    priorityDialogTask?.let { taskWithSubs ->
        ChangePriorityDialog(
            task = taskWithSubs.task,
            onDismiss = { priorityDialogTask = null },
            onSelectPriority = { priority ->
                priorityDialogTask = null
                onUpdateTaskPriority(taskWithSubs.task, priority)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoardColumnCard(
    column: BoardColumnData,
    listState: LazyListState,
    isDropHighlighted: Boolean,
    canMoveCategoryLeft: Boolean,
    canMoveCategoryRight: Boolean,
    canOpenReorderSheet: Boolean,
    onMoveCategoryLeft: (() -> Unit)?,
    onMoveCategoryRight: (() -> Unit)?,
    onOpenReorderSheetClick: (() -> Unit)?,
    draggedTaskId: String?,
    insertTargetTaskId: String?,
    insertAfter: Boolean,
    pendingCompletedIds: Set<String>,
    showPriorityBadges: Boolean,
    onTaskClick: (String) -> Unit,
    onTaskCompleteToggle: (TaskEntity) -> Unit,
    onAddTask: () -> Unit,
    onRequestMoveDialog: (TaskWithSubTasks) -> Unit,
    onRequestPriorityDialog: (TaskWithSubTasks) -> Unit,
    onDeleteTask: (TaskWithSubTasks) -> Unit,
    onColumnPositioned: (Rect) -> Unit,
    onCardPositioned: (String, Rect) -> Unit,
    onStartDrag: (TaskWithSubTasks, Offset, Offset, Float) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val columnSurface by animateColorAsState(
        targetValue = if (isDropHighlighted) {
            colors.cobalt.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
        } else {
            if (colors.isDark) Color(0xFF171014) else Color(0xFFF6E7EE)
        },
        animationSpec = tween(160),
        label = "colDropBg"
    )
    val columnBorder by animateColorAsState(
        targetValue = if (isDropHighlighted) colors.cobalt else colors.pillBorder.copy(alpha = 0.7f),
        animationSpec = tween(160),
        label = "colDropBorder"
    )

    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .onGloballyPositioned { onColumnPositioned(it.boundsInRoot()) }
            .drawWithContent {
                drawContent()
                if (isDropHighlighted) {
                    drawRoundRect(
                        color = colors.cobalt,
                        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
            }
            .testTag("board_column_${column.id}"),
        shape = RoundedCornerShape(22.dp),
        color = columnSurface,
        border = if (isDropHighlighted) null else BorderStroke(1.dp, columnBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Column header (press and hold to open the reorder & edit categories sheet)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (canOpenReorderSheet && onOpenReorderSheetClick != null) {
                                Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClickLabel = "Reorder or edit categories",
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenReorderSheetClick()
                                    }
                                )
                            } else Modifier
                        )
                        .semantics {
                            val actions = buildList {
                                if (canMoveCategoryLeft && onMoveCategoryLeft != null) {
                                    add(CustomAccessibilityAction("Move category left") { onMoveCategoryLeft(); true })
                                }
                                if (canMoveCategoryRight && onMoveCategoryRight != null) {
                                    add(CustomAccessibilityAction("Move category right") { onMoveCategoryRight(); true })
                                }
                            }
                            if (actions.isNotEmpty()) customActions = actions
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("board_col_header_${column.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (column.icon != null) {
                        Icon(
                            imageVector = column.icon,
                            contentDescription = null,
                            tint = column.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(column.accentColor)
                        )
                    }

                    Text(
                        text = column.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.pillBorder)
                    ) {
                        Text(
                            text = column.tasks.size.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.mutedInk,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onAddTask,
                    modifier = Modifier.testTag("board_add_${column.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add task to ${column.title}",
                        tint = colors.cobalt,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (column.tasks.isEmpty()) {
                    item(key = "empty_${column.id}") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .drawWithContent {
                                    drawContent()
                                    drawRoundRect(
                                        color = if (isDropHighlighted) colors.cobalt else colors.pillBorder,
                                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                        style = Stroke(
                                            width = 1.4.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                        )
                                    )
                                }
                                .clickable(role = Role.Button, onClick = onAddTask)
                                .padding(horizontal = 14.dp, vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isDropHighlighted) "Drop task here" else "No tasks yet",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDropHighlighted) colors.cobalt else colors.mutedInk
                                    )
                                )
                                if (!isDropHighlighted) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap + to add one",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.subtleInk
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = column.tasks,
                        key = { _, item -> item.task.id }
                    ) { _, item ->
                        val isDragged = draggedTaskId == item.task.id
                        val showLineBefore = insertTargetTaskId == item.task.id && !insertAfter && !isDragged
                        val showLineAfter = insertTargetTaskId == item.task.id && insertAfter && !isDragged
                        var cardRect by remember { mutableStateOf(Rect.Zero) }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showLineBefore) {
                                BoardInsertLine()
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (isDragged) 0.25f else 1f)
                                    .onGloballyPositioned { coords ->
                                        val bounds = coords.boundsInRoot()
                                        cardRect = bounds
                                        onCardPositioned(item.task.id, bounds)
                                    }
                                    .pointerInput(item.task.id, column.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { localOffset ->
                                                val pointerRoot = Offset(
                                                    x = cardRect.left + localOffset.x,
                                                    y = cardRect.top + localOffset.y
                                                )
                                                onStartDrag(item, localOffset, pointerRoot, cardRect.width)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                onDragMove(dragAmount)
                                            },
                                            onDragEnd = { onDragEnd() },
                                            onDragCancel = { onDragCancel() }
                                        )
                                    }
                                    .testTag("board_task_card_${item.task.id}")
                            ) {
                                BoardTaskCardVisual(
                                    item = item,
                                    pendingCompleted = pendingCompletedIds.contains(item.task.id),
                                    showPriorityBadge = showPriorityBadges,
                                    isDragging = false,
                                    onCheckToggle = { onTaskCompleteToggle(item.task) },
                                    onClick = { onTaskClick(item.task.id) },
                                    onOpenMoveDialog = { onRequestMoveDialog(item) },
                                    onOpenPriorityDialog = { onRequestPriorityDialog(item) },
                                    onDelete = { onDeleteTask(item) }
                                )
                            }
                            if (showLineAfter) {
                                Spacer(modifier = Modifier.height(6.dp))
                                BoardInsertLine()
                            }
                        }
                    }
                }

                item(key = "footer_add_${column.id}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onAddTask)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add task",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.mutedInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardInsertLine() {
    val colors = SixtyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(colors.cobalt)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.cobalt)
        )
    }
}

@Composable
private fun BoardTaskCardVisual(
    item: TaskWithSubTasks,
    pendingCompleted: Boolean,
    showPriorityBadge: Boolean,
    isDragging: Boolean,
    onCheckToggle: () -> Unit,
    onClick: () -> Unit,
    onOpenMoveDialog: () -> Unit,
    onOpenPriorityDialog: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = SixtyTheme.colors
    val task = item.task
    val priority = task.priorityEnum
    val recurrence = task.recurrenceEnum
    val bgColor = colors.fillFor(priority)
    val borderColor = if (isDragging) colors.cobalt else colors.borderFor(priority)
    val cardAlpha by animateFloatAsState(
        targetValue = if (pendingCompleted) 0.56f else 1f,
        animationSpec = tween(180),
        label = "boardCardAlpha"
    )
    var menuExpanded by remember { mutableStateOf(false) }

    val subDone = remember(item.subTasks) { item.subTasks.count { it.isCompleted } }
    val subTotal = item.subTasks.size
    val dateLabel = remember(task.dueDate, task.dueTime) {
        buildString {
            if (!task.dueDate.isNullOrBlank()) {
                append(DateUtils.formatFriendlyDate(task.dueDate))
                if (!task.dueTime.isNullOrBlank()) append(" · ")
            }
            if (!task.dueTime.isNullOrBlank()) {
                append(DateUtils.formatFriendlyTime(task.dueTime))
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Move to column") { onOpenMoveDialog(); true },
                    CustomAccessibilityAction("Change priority") { onOpenPriorityDialog(); true }
                )
            },
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        shadowElevation = if (isDragging) 10.dp else 1.dp,
        border = BorderStroke(if (isDragging) 1.8.dp else 1.dp, borderColor),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // 48.dp check target
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Checkbox, onClick = onCheckToggle)
                        .semantics { contentDescription = "Complete ${task.title}" },
                    contentAlignment = Alignment.Center
                ) {
                    val checkColor = if (pendingCompleted) colors.teal else colors.dotFor(priority)
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (pendingCompleted) colors.teal else Color.Transparent)
                            .border(2.dp, checkColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (pendingCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 12.dp, end = 4.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                            textDecoration = if (pendingCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (dateLabel.isNotEmpty() || subTotal > 0 || recurrence != RecurrenceRule.NONE || (showPriorityBadge && priority != Priority.NONE)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (showPriorityBadge && priority != Priority.NONE) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.dotFor(priority).copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = priority.badgeCode,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = colors.dotFor(priority),
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                            if (dateLabel.isNotEmpty()) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.mutedInk
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            if (recurrence != RecurrenceRule.NONE) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = recurrence.label,
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (subTotal > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Checklist,
                                        contentDescription = "Subtasks",
                                        tint = colors.mutedInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "$subDone/$subTotal",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.mutedInk,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 48.dp overflow / move menu button
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("board_card_menu_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options for ${task.title}",
                            tint = colors.mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.card
                    ) {
                        DropdownMenuItem(
                            text = { Text("Move to...") },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenMoveDialog()
                            },
                            modifier = Modifier.testTag("board_move_action_${task.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Change priority") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Flag, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenPriorityDialog()
                            },
                            modifier = Modifier.testTag("board_priority_action_${task.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Edit details") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = colors.ragRedDot) },
                            leadingIcon = {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.ragRedDot)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveTaskColumnDialog(
    taskTitle: String,
    grouping: TaskGrouping,
    columns: List<BoardColumnData>,
    item: TaskWithSubTasks,
    onSelectColumn: (BoardColumnData) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SixtyTheme.colors
    val heading = when (grouping) {
        TaskGrouping.CATEGORY -> "Move to category"
        TaskGrouping.PRIORITY -> "Move to priority"
        TaskGrouping.DUE_DATE -> "Reschedule to"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Column {
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = taskTitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                columns.forEach { col ->
                    val isCurrent = col.isCurrentTargetFor(item)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) colors.cobalt.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable(enabled = !isCurrent, role = Role.Button) {
                                onSelectColumn(col)
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("move_target_${col.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (col.icon != null) {
                            Icon(
                                imageVector = col.icon,
                                contentDescription = null,
                                tint = col.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(col.accentColor)
                            )
                        }
                        Text(
                            text = col.title,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) colors.cobalt else colors.ink
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (isCurrent) {
                            Text(
                                text = "Current",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.cobalt,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.mutedInk)
            }
        }
    )
}

@Composable
private fun AddCategoryBoardButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Box(
        modifier = modifier.padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 14.dp)
                .testTag("board_add_category_card"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.cobalt,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = "New board",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.cobalt
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
