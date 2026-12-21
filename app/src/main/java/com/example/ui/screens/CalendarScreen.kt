package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.DateUtils
import com.example.data.SwipeAction
import com.example.data.TaskEntity
import com.example.data.TaskWithSubTasks
import com.example.ui.HomeUiState
import com.example.ui.components.DirectionalTextWipe
import com.example.ui.components.PastelTaskRow
import com.example.ui.components.SwipeActionContainer
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.components.swipeActionSpec
import com.example.ui.theme.SixtyTheme

private val WEEKDAY_HEADERS = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

@Composable
fun CalendarScreen(
    state: HomeUiState,
    selectedDateKey: String,
    onSelectDate: (String) -> Unit,
    onBack: () -> Unit,
    onTaskClick: (String) -> Unit,
    onTaskCompleteToggle: (TaskEntity) -> Unit,
    onAddTaskForDate: (String) -> Unit,
    onCommitTaskOrder: (String?, List<TaskEntity>) -> Unit,
    onMoveTaskToCategory: (TaskEntity, String?, Boolean) -> Unit = { _, _, _ -> },
    onDeleteTask: (TaskWithSubTasks) -> Unit = {},
    onCycleTaskPriority: (TaskEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }
    val haptics = LocalHapticFeedback.current

    var displayedMonth by remember { mutableStateOf(DateUtils.yearMonthFromKey(selectedDateKey)) }
    val gridCells = remember(displayedMonth) { DateUtils.buildMondayStartGrid(displayedMonth) }

    val tasksByDate = remember(state.activeTasks) {
        state.activeTasks
            .map { it.task }
            .filter { !it.dueDate.isNullOrBlank() }
            .groupBy { it.dueDate!! }
    }

    val selectedDayTaskItems = remember(state.activeTasks, selectedDateKey) {
        state.activeTasks
            .filter { it.task.dueDate == selectedDateKey }
            .sortedBy { it.task.sortOrder }
    }
    val selectedDayTasks = remember(selectedDayTaskItems) {
        selectedDayTaskItems.map { it.task }
    }

    var draggedTaskId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragFingerY by remember { mutableFloatStateOf(0f) }
    var listTopInRoot by remember { mutableFloatStateOf(0f) }
    val itemBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    var manageTaskTarget by remember { mutableStateOf<TaskWithSubTasks?>(null) }
    var taskPendingMoveDialog by remember { mutableStateOf<TaskEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 680.dp)
            .testTag("calendar_screen_root")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = colors.card,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.pillBorder)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("calendar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = "Calendar Planning",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.card,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.pillBorder)
            ) {
                TextButton(
                    onClick = {
                        val today = DateUtils.todayKey()
                        onSelectDate(today)
                        displayedMonth = DateUtils.yearMonthFromKey(today)
                    },
                    modifier = Modifier.testTag("calendar_today_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.cobalt,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onGloballyPositioned { coords ->
                    listTopInRoot = coords.positionInRoot().y
                },
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "calendar_card") {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, colors.pillBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.canvas,
                                border = BorderStroke(1.dp, colors.pillBorder)
                            ) {
                                IconButton(
                                    onClick = { displayedMonth = displayedMonth.plusMonths(-1) },
                                    modifier = Modifier.testTag("calendar_prev_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous month",
                                        tint = colors.ink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            DirectionalTextWipe(
                                key = displayedMonth,
                                reduceMotion = reduceMotion
                            ) {
                                Text(
                                    text = displayedMonth.formatLabel(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = colors.canvas,
                                border = BorderStroke(1.dp, colors.pillBorder)
                            ) {
                                IconButton(
                                    onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                                    modifier = Modifier.testTag("calendar_next_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Next month",
                                        tint = colors.ink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            WEEKDAY_HEADERS.forEach { day ->
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = colors.mutedInk,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        gridCells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                week.forEach { cell ->
                                    val isSelected = cell.dateKey == selectedDateKey
                                    val dayTasks = tasksByDate[cell.dateKey].orEmpty()
                                    val dotColors = remember(dayTasks, colors) {
                                        dayTasks
                                            .sortedBy { it.priorityEnum.sortRank }
                                            .take(3)
                                            .map { colors.dotFor(it.priorityEnum) }
                                    }
                                    val circleColor by animateColorAsState(
                                        targetValue = if (isSelected) colors.cobalt else Color.Transparent,
                                        animationSpec = tween(180),
                                        label = "dayCircle"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = true, color = colors.cobalt),
                                                role = Role.Button,
                                                onClick = {
                                                    onSelectDate(cell.dateKey)
                                                    if (!cell.isCurrentMonth) {
                                                        displayedMonth = DateUtils.yearMonthFromKey(cell.dateKey)
                                                    }
                                                }
                                            )
                                            .semantics {
                                                contentDescription = buildString {
                                                    append(DateUtils.formatLongDate(cell.dateKey))
                                                    if (dayTasks.isNotEmpty()) append(", ${dayTasks.size} tasks")
                                                    if (isSelected) append(", selected")
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(circleColor)
                                                    .then(
                                                        if (cell.isToday && !isSelected) {
                                                            Modifier.border(1.5.dp, colors.cobalt, CircleShape)
                                                        } else {
                                                            Modifier
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = cell.dayOfMonth.toString(),
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        color = when {
                                                            isSelected -> Color.White
                                                            !cell.isCurrentMonth -> colors.subtleInk
                                                            cell.isToday -> colors.cobalt
                                                            else -> colors.ink
                                                        },
                                                        fontWeight = if (isSelected || cell.isToday) FontWeight.Bold else FontWeight.Medium,
                                                        fontFeatureSettings = "tnum",
                                                        fontSize = 14.5.sp
                                                    )
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.height(5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                dotColors.forEach { dotColor ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) Color.White.copy(alpha = 0.9f) else dotColor
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "selected_day_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DirectionalTextWipe(
                        key = selectedDateKey,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Tasks for ${DateUtils.formatFriendlyDate(selectedDateKey)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        )
                    }
                    IconButton(
                        onClick = { onAddTaskForDate(selectedDateKey) },
                        modifier = Modifier.testTag("calendar_quick_add_day")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add task for ${DateUtils.formatFriendlyDate(selectedDateKey)}",
                            tint = colors.cobalt
                        )
                    }
                }
            }

            if (selectedDayTasks.isEmpty()) {
                item(key = "empty_day") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = colors.subtleInk,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Clear schedule",
                                style = MaterialTheme.typography.titleMedium.copy(color = colors.ink)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No tasks due on ${DateUtils.formatFriendlyDate(selectedDateKey)}.",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onAddTaskForDate(selectedDateKey) },
                                shape = RoundedCornerShape(22.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                                modifier = Modifier.testTag("calendar_empty_add_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add task for ${DateUtils.formatFriendlyDate(selectedDateKey)}")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = selectedDayTaskItems,
                    key = { _, item -> "cal_task_${item.task.id}" }
                ) { _, item ->
                    val task = item.task
                    val isDragging = draggedTaskId == task.id
                    val handleTaskSwipe: (SwipeAction) -> (() -> Unit)? = { action ->
                        when (action) {
                            SwipeAction.NONE -> null
                            SwipeAction.COMPLETE -> { { onTaskCompleteToggle(task) } }
                            SwipeAction.MANAGE -> { { manageTaskTarget = item } }
                            SwipeAction.MOVE -> { { taskPendingMoveDialog = task } }
                            SwipeAction.DELETE -> { { onDeleteTask(item) } }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                if (isDragging) translationY = dragOffsetY
                            }
                            .onGloballyPositioned { coords ->
                                val top = coords.positionInRoot().y - listTopInRoot
                                itemBounds[task.id] = top to (top + coords.size.height)
                            }
                            .pointerInput(task.id, selectedDayTasks) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startOffset ->
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggedTaskId = task.id
                                        dragOffsetY = 0f
                                        dragFingerY = (itemBounds[task.id]?.first ?: 0f) + startOffset.y
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffsetY += amount.y
                                        dragFingerY += amount.y
                                    },
                                    onDragEnd = {
                                        val dragged = selectedDayTasks.firstOrNull { it.id == draggedTaskId }
                                        if (dragged != null) {
                                            val target = selectedDayTasks
                                                .mapNotNull { t ->
                                                    val b = itemBounds[t.id] ?: return@mapNotNull null
                                                    t to kotlin.math.abs(dragFingerY - (b.first + b.second) / 2f)
                                                }
                                                .minByOrNull { it.second }?.first
                                            if (target != null && target.id != dragged.id) {
                                                val mutable = selectedDayTasks.toMutableList()
                                                mutable.removeAll { it.id == dragged.id }
                                                val targetIdx = mutable.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
                                                mutable.add(targetIdx, dragged)
                                                onCommitTaskOrder(dragged.categoryId, mutable.filter { it.categoryId == dragged.categoryId })
                                            }
                                        }
                                        draggedTaskId = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggedTaskId = null
                                        dragOffsetY = 0f
                                    }
                                )
                            }
                    ) {
                        SwipeActionContainer(
                            shape = RoundedCornerShape(16.dp),
                            enabled = draggedTaskId == null,
                            leftSwipeSpec = swipeActionSpec(state.preferences.swipeLeftAction, colors),
                            onSwipeLeft = handleTaskSwipe(state.preferences.swipeLeftAction),
                            rightSwipeSpec = swipeActionSpec(state.preferences.swipeRightAction, colors),
                            onSwipeRight = handleTaskSwipe(state.preferences.swipeRightAction)
                        ) {
                            PastelTaskRow(
                                task = task,
                                pendingCompleted = state.pendingCompletedIds.contains(task.id),
                                isDragging = isDragging,
                                onCheckToggle = { onTaskCompleteToggle(task) },
                                onClick = { onTaskClick(task.id) }
                            )
                        }
                    }
                }
            }
        }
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
            onCyclePriority = {
                manageTaskTarget = null
                onCycleTaskPriority(item.task)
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
}
