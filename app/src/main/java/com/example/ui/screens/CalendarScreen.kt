package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.rounded.Repeat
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.DateUtils
import com.example.data.ExternalCalendarEventEntity
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.SwipeAction
import com.example.data.TaskEntity
import com.example.data.TaskWithSubTasks
import com.example.ui.HomeUiState
import com.example.ui.components.CalmGlassSurface
import com.example.ui.components.DirectionalTextWipe
import com.example.ui.components.PastelTaskRow
import com.example.ui.components.SwipeActionContainer
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.components.parseCategoryColor
import com.example.ui.components.swipeActionSpec
import com.example.ui.theme.SixtyTheme

private val WEEKDAY_HEADERS = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

enum class CalendarViewMode(val label: String) {
    DAY("Day"),
    MONTH("Month")
}

private data class CalendarDisplayItem(
    val source: TaskWithSubTasks,
    val dateKey: String,
    val isProjected: Boolean
) {
    val rowKey: String get() = if (isProjected) "proj_${source.task.id}_$dateKey" else "cal_task_${source.task.id}"
}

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
    modifier: Modifier = Modifier,
    onMoveTaskToCategory: (TaskEntity, String?, Boolean) -> Unit = { _, _, _ -> },
    onDeleteTask: (TaskWithSubTasks) -> Unit = {},
    onCycleTaskPriority: (TaskEntity) -> Unit = {},
    onUpdateTaskPriority: (TaskEntity, Priority) -> Unit = { _, _ -> },
    onMoveAllOverdueToToday: () -> Unit = {},
    onPlanItClick: (TaskEntity) -> Unit = {},
    onAddTaskInSlot: (dateKey: String, startTimeKey: String, durationMinutes: Int) -> Unit = { _, _, _ -> }
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }
    val haptics = LocalHapticFeedback.current

    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var displayedMonth by remember { mutableStateOf(DateUtils.yearMonthFromKey(selectedDateKey)) }
    val gridCells = remember(displayedMonth) { DateUtils.buildMondayStartGrid(displayedMonth) }
    val categoryById = remember(state.categories) { state.categories.associateBy { it.id } }
    val externalEventsByDate = remember(state.externalCalendarEvents) {
        state.externalCalendarEvents.groupBy { it.dateKey }
    }

    val todayKey = remember { DateUtils.todayKey() }
    val gridStartKey = gridCells.first().dateKey
    val gridEndKey = gridCells.last().dateKey
    val upcomingHorizonKey = remember(selectedDateKey) { DateUtils.plusDaysKey(selectedDateKey, 90) }
    val projectionStartKey = if (selectedDateKey < gridStartKey) selectedDateKey else gridStartKey
    val projectionEndKey = if (upcomingHorizonKey > gridEndKey) upcomingHorizonKey else gridEndKey

    val itemsByDate = remember(state.activeTasks, projectionStartKey, projectionEndKey, todayKey) {
        val grouped = mutableMapOf<String, MutableList<CalendarDisplayItem>>()
        state.activeTasks.forEach { item ->
            val task = item.task
            val baseDate = task.dueDate?.takeIf { it.isNotBlank() }
            if (baseDate != null) {
                grouped.getOrPut(baseDate) { mutableListOf() }.add(
                    CalendarDisplayItem(source = item, dateKey = baseDate, isProjected = false)
                )
            }
            val rule = task.recurrenceEnum
            if (rule != RecurrenceRule.NONE && baseDate != null) {
                val futureDates = DateUtils.projectFutureOccurrences(
                    baseDateKey = baseDate,
                    rule = rule,
                    fromDateKey = projectionStartKey,
                    toDateKey = projectionEndKey,
                    anchorDayOfMonth = task.recurrenceAnchorDay,
                    endDateKey = task.recurrenceEndDate,
                    referenceToday = todayKey
                )
                futureDates.forEach { futureKey ->
                    if (futureKey != baseDate) {
                        grouped.getOrPut(futureKey) { mutableListOf() }.add(
                            CalendarDisplayItem(source = item, dateKey = futureKey, isProjected = true)
                        )
                    }
                }
            }
        }
        grouped.mapValues { (_, list) ->
            list.sortedWith(
                compareBy<CalendarDisplayItem> { it.isProjected }
                    .thenBy { it.source.task.dueTime ?: "99:99" }
                    .thenBy { it.source.task.sortOrder }
            )
        }
    }

    val upcomingGroups = remember(itemsByDate, selectedDateKey) {
        itemsByDate.entries
            .filter { it.key >= selectedDateKey }
            .sortedBy { it.key }
            .map { (dateKey, items) -> dateKey to items }
    }
    val totalUpcomingCount = remember(upcomingGroups) {
        upcomingGroups.sumOf { it.second.size }
    }
    val selectedDayHasTasks = itemsByDate[selectedDateKey].orEmpty().isNotEmpty()

    var draggedTaskId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragFingerY by remember { mutableFloatStateOf(0f) }
    var listTopInRoot by remember { mutableFloatStateOf(0f) }
    val itemBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    var manageTaskTarget by remember { mutableStateOf<TaskWithSubTasks?>(null) }
    var taskPendingMoveDialog by remember { mutableStateOf<TaskEntity?>(null) }
    var taskPendingPriorityDialog by remember { mutableStateOf<TaskEntity?>(null) }

    val weekCount = remember(gridCells) { (gridCells.size / 7).coerceAtLeast(5) }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockClearance = navBarBottom + 108.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("calendar_screen_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        val usableHeight = (maxHeight - dockClearance).coerceAtLeast(0.dp)
        val needsTightLayout = usableHeight < (if (weekCount >= 6) 760.dp else 720.dp)
        val isVeryTight = usableHeight < (if (weekCount >= 6) 660.dp else 640.dp)
        val horizontalPadding = 16.dp
        val topBarVerticalPadding = when {
            isVeryTight -> 2.dp
            needsTightLayout -> 4.dp
            else -> 10.dp
        }
        val calendarCardHorizontalPadding = if (needsTightLayout) 10.dp else 14.dp
        val calendarCardVerticalPadding = when {
            isVeryTight -> 6.dp
            needsTightLayout -> 8.dp
            else -> 12.dp
        }
        val monthToWeekdayGap = when {
            isVeryTight -> 3.dp
            needsTightLayout -> 5.dp
            else -> 10.dp
        }
        val weekdayToGridGap = when {
            isVeryTight -> 1.dp
            needsTightLayout -> 3.dp
            else -> 6.dp
        }
        val weekRowVerticalPadding = if (needsTightLayout) 0.dp else 2.dp
        val dayCircleSize = when {
            isVeryTight -> 26.dp
            needsTightLayout -> 28.dp
            else -> 32.dp
        }
        val dayFontSize = if (isVeryTight) 13.sp else if (needsTightLayout) 13.5.sp else 14.5.sp
        val ribbonSpacerHeight = if (needsTightLayout) 1.dp else 2.dp
        val ribbonBoxHeight = if (needsTightLayout) 8.dp else 10.dp
        val listSpacing = when {
            isVeryTight -> 4.dp
            needsTightLayout -> 6.dp
            else -> 8.dp
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 680.dp)
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = topBarVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CalmGlassSurface(shape = CircleShape) {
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

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CalendarViewMode.entries.forEach { mode ->
                        val active = viewMode == mode
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (active) colors.cobalt else Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { viewMode = mode }
                                .testTag("calendar_mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (active) Color.White else colors.mutedInk,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            CalmGlassSurface(shape = RoundedCornerShape(24.dp)) {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val today = DateUtils.todayKey()
                        onSelectDate(today)
                        displayedMonth = DateUtils.yearMonthFromKey(today)
                    },
                    modifier = Modifier.testTag("calendar_today_button"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (colors.isDark) Color(0xFFF082AF) else colors.cobalt,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        if (viewMode == CalendarViewMode.DAY) {
            DayScheduleTimeline(
                selectedDateKey = selectedDateKey,
                activeTasks = state.activeTasks,
                completedTasks = state.completedTasks,
                externalEvents = state.externalCalendarEvents,
                categories = state.categories,
                onSelectDate = { key ->
                    onSelectDate(key)
                    displayedMonth = DateUtils.yearMonthFromKey(key)
                },
                onTaskClick = onTaskClick,
                onPlanItClick = onPlanItClick,
                onAddTaskInSlot = onAddTaskInSlot,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = dockClearance)
            )
        } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onGloballyPositioned { coords ->
                    listTopInRoot = coords.positionInRoot().y
                },
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 4.dp,
                bottom = dockClearance
            ),
            verticalArrangement = Arrangement.spacedBy(listSpacing)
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
                            .padding(
                                horizontal = calendarCardHorizontalPadding,
                                vertical = calendarCardVerticalPadding
                            )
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
                                        fontWeight = FontWeight.SemiBold,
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

                        Spacer(modifier = Modifier.height(monthToWeekdayGap))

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

                        Spacer(modifier = Modifier.height(weekdayToGridGap))

                        gridCells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = weekRowVerticalPadding),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                week.forEach { cell ->
                                    val isSelected = cell.dateKey == selectedDateKey
                                    val dayItems = itemsByDate[cell.dateKey].orEmpty()
                                    val dayExternal = externalEventsByDate[cell.dateKey].orEmpty()
                                    val hasRealTasks = dayItems.any { !it.isProjected }
                                    val hasTasks = dayItems.isNotEmpty() || dayExternal.isNotEmpty()
                                    val totalDayCount = dayItems.size + dayExternal.size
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
                                                    if (hasRealTasks) {
                                                        append(", ${dayItems.size} tasks")
                                                    } else if (dayItems.isNotEmpty()) {
                                                        append(", ${dayItems.size} repeating preview")
                                                    }
                                                    if (dayExternal.isNotEmpty()) {
                                                        append(", ${dayExternal.size} fixed events")
                                                    }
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
                                                    .size(dayCircleSize)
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
                                                        fontWeight = if (isSelected || cell.isToday) FontWeight.SemiBold else FontWeight.Medium,
                                                        fontFeatureSettings = "tnum",
                                                        fontSize = dayFontSize
                                                    )
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(ribbonSpacerHeight))
                                            Box(
                                                modifier = Modifier.height(ribbonBoxHeight),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (hasTasks) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.testTag("calendar_ribbon_${cell.dateKey}")
                                                    ) {
                                                        val fixedDotColor = if (colors.isDark) {
                                                            Color(0xFF94A3B8)
                                                        } else {
                                                            Color(0xFF64748B)
                                                        }
                                                        val dotColors = buildList {
                                                            dayItems.forEach { item ->
                                                                val cat = item.source.task.categoryId?.let { categoryById[it] }
                                                                val c = if (cat != null && !cat.colorHex.isNullOrBlank()) {
                                                                    parseCategoryColor(cat.colorHex, colors.cobalt)
                                                                } else {
                                                                    colors.dotFor(item.source.task.priorityEnum).takeIf {
                                                                        item.source.task.priorityEnum != Priority.NONE
                                                                    } ?: colors.cobalt
                                                                }
                                                                add(
                                                                    when {
                                                                        isSelected -> Color.White.copy(alpha = 0.92f)
                                                                        item.isProjected -> c.copy(alpha = 0.45f)
                                                                        !cell.isCurrentMonth -> c.copy(alpha = 0.55f)
                                                                        else -> c
                                                                    }
                                                                )
                                                            }
                                                            dayExternal.forEach { _ ->
                                                                add(
                                                                    if (isSelected) Color.White.copy(alpha = 0.72f)
                                                                    else if (!cell.isCurrentMonth) fixedDotColor.copy(alpha = 0.45f)
                                                                    else fixedDotColor
                                                                )
                                                            }
                                                        }.take(3)

                                                        dotColors.forEach { dotColor ->
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(dotColor)
                                                            )
                                                        }
                                                        if (totalDayCount > 3) {
                                                            Text(
                                                                text = "+${totalDayCount - 3}",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    color = if (isSelected) Color.White else colors.mutedInk,
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    fontFeatureSettings = "tnum"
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
                }
            }

            item(key = "selected_day_summary") {
                val selTasks = itemsByDate[selectedDateKey].orEmpty()
                val selFixed = externalEventsByDate[selectedDateKey].orEmpty()
                MonthDaySummaryCard(
                    dateKey = selectedDateKey,
                    tasks = selTasks,
                    fixedEvents = selFixed,
                    compact = isVeryTight,
                    onOpenDay = { viewMode = CalendarViewMode.DAY },
                    onTaskClick = onTaskClick
                )
            }

            item(key = "upcoming_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (needsTightLayout) 0.dp else 8.dp,
                            bottom = if (needsTightLayout) 0.dp else 2.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Upcoming Tasks",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                        )
                        if (totalUpcomingCount > 0) {
                            Text(
                                text = if (selectedDateKey == todayKey) {
                                    "$totalUpcomingCount scheduled · soonest first"
                                } else {
                                    "$totalUpcomingCount from ${DateUtils.formatFriendlyDate(selectedDateKey)} forward"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.mutedInk,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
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

            if (state.overdueActiveCount > 0) {
                item(key = "overdue_catchup_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.ragRedMuted,
                        border = BorderStroke(1.dp, colors.ragRedBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_overdue_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (state.overdueActiveCount == 1) {
                                    "1 overdue task"
                                } else {
                                    "${state.overdueActiveCount} overdue tasks"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.ragRedDot,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onMoveAllOverdueToToday,
                                modifier = Modifier.testTag("calendar_move_overdue_button")
                            ) {
                                Text(
                                    text = "Move to Today",
                                    color = colors.cobalt,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (upcomingGroups.isEmpty()) {
                item(key = "empty_upcoming") {
                    val friendlyDate = DateUtils.formatFriendlyDate(selectedDateKey)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (needsTightLayout) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = colors.subtleInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Clear schedule",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.ink
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No upcoming tasks scheduled yet.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { onAddTaskForDate(selectedDateKey) },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.cobalt,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("calendar_empty_add_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Add task for $friendlyDate",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.subtleInk,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Clear schedule",
                                    style = MaterialTheme.typography.titleMedium.copy(color = colors.ink),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No upcoming tasks scheduled yet.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onAddTaskForDate(selectedDateKey) },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.cobalt,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("calendar_empty_add_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Add task for $friendlyDate",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (!selectedDayHasTasks) {
                    item(key = "selected_day_empty_hint") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.card,
                            border = BorderStroke(1.dp, colors.pillBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Nothing due on ${DateUtils.formatFriendlyDate(selectedDateKey)}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { onAddTaskForDate(selectedDateKey) },
                                    modifier = Modifier.testTag("calendar_empty_add_button")
                                ) {
                                    Text(
                                        text = "Add",
                                        color = colors.cobalt,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                upcomingGroups.forEach { (dateKey, groupItems) ->
                    val isOverdue = dateKey < todayKey
                    val isSelectedGroup = dateKey == selectedDateKey
                    val hasRealInGroup = groupItems.any { !it.isProjected }
                    val groupRealTasks = groupItems.filter { !it.isProjected }.map { it.source.task }

                    item(key = "cal_grp_$dateKey") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectDate(dateKey)
                                    displayedMonth = DateUtils.yearMonthFromKey(dateKey)
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("calendar_group_header_$dateKey"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                val grpColor = when {
                                    isOverdue -> colors.ragRedDot
                                    !hasRealInGroup -> colors.cobalt.copy(alpha = 0.5f)
                                    else -> colors.cobalt
                                }
                                BlueRibbonIndicator(
                                    color = grpColor,
                                    accentColor = grpColor,
                                    selected = false,
                                    widthDp = 14f,
                                    heightDp = 7f
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isOverdue) {
                                        "Overdue · ${DateUtils.formatFriendlyDate(dateKey)}"
                                    } else {
                                        DateUtils.formatUpcomingGroupDate(dateKey)
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelectedGroup || dateKey == todayKey) FontWeight.SemiBold else FontWeight.Medium,
                                        color = when {
                                            isOverdue -> colors.ragRedDot
                                            isSelectedGroup -> colors.cobalt
                                            else -> colors.ink
                                        }
                                    )
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isOverdue -> colors.ragRedDot.copy(alpha = 0.14f)
                                    isSelectedGroup -> colors.cobalt.copy(alpha = 0.14f)
                                    else -> colors.mutedInk.copy(alpha = 0.14f)
                                }
                            ) {
                                Text(
                                    text = groupItems.size.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = when {
                                            isOverdue -> colors.ragRedDot
                                            isSelectedGroup -> colors.cobalt
                                            else -> colors.mutedInk
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = groupItems,
                        key = { _, displayItem -> displayItem.rowKey }
                    ) { _, displayItem ->
                        val item = displayItem.source
                        val task = item.task

                        if (displayItem.isProjected) {
                            ProjectedRecurringTaskRow(
                                item = item,
                                occurrenceDateKey = displayItem.dateKey,
                                onClick = { onTaskClick(task.id) }
                            )
                        } else {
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

                            val liveGroupTasks by rememberUpdatedState(groupRealTasks)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        val top = coords.positionInRoot().y - listTopInRoot
                                        itemBounds[task.id] = top to (top + coords.size.height)
                                    }
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .pointerInput(task.id) {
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
                                                val currentTasks = liveGroupTasks
                                                val dragged = currentTasks.firstOrNull { it.id == draggedTaskId }
                                                if (dragged != null) {
                                                    val siblings = currentTasks.filter { it.id != dragged.id }
                                                    val targetEntry = siblings
                                                        .mapNotNull { t ->
                                                            val b = itemBounds[t.id] ?: return@mapNotNull null
                                                            Triple(t, b.first, b.second)
                                                        }
                                                        .minByOrNull { (_, top, bottom) ->
                                                            kotlin.math.abs(dragFingerY - (top + bottom) / 2f)
                                                        }
                                                    if (targetEntry != null) {
                                                        val (target, top, bottom) = targetEntry
                                                        val mutable = siblings.toMutableList()
                                                        val refIdx = mutable.indexOfFirst { it.id == target.id }
                                                        val insertIdx = if (dragFingerY > (top + bottom) / 2f) {
                                                            (refIdx + 1).coerceAtMost(mutable.size)
                                                        } else {
                                                            refIdx.coerceAtLeast(0)
                                                        }
                                                        mutable.add(insertIdx, dragged)
                                                        val sameCatNew = mutable.filter { it.categoryId == dragged.categoryId }
                                                        val sameCatOld = currentTasks.filter { it.categoryId == dragged.categoryId }
                                                        if (sameCatNew.map { it.id } != sameCatOld.map { it.id }) {
                                                            onCommitTaskOrder(dragged.categoryId, sameCatNew)
                                                        }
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
                                    .graphicsLayer {
                                        if (isDragging) translationY = dragOffsetY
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
                                        subTasks = item.subTasks,
                                        showPriorityBadge = true,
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
}

/**
 * Compact cobalt-blue swallowtail ribbon marker used to highlight dates with scheduled tasks
 * and anchor upcoming date group headers.
 */
@Composable
private fun BlueRibbonIndicator(
    color: Color,
    accentColor: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    widthDp: Float = 18f,
    heightDp: Float = 6f
) {
    val fillColor = if (selected) accentColor else color
    Canvas(modifier = modifier.size(width = widthDp.dp, height = heightDp.dp)) {
        val w = size.width
        val h = size.height
        val notch = w * 0.14f
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w - notch, h * 0.5f)
            lineTo(w, h)
            lineTo(0f, h)
            lineTo(notch, h * 0.5f)
            close()
        }
        drawPath(path = path, color = fillColor, style = Fill)
        if (!selected && widthDp >= 16f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(notch + 1f, h * 0.18f),
                size = Size((w - (notch + 1f) * 2f).coerceAtLeast(0f), h * 0.22f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

@Composable
private fun ProjectedRecurringTaskRow(
    item: TaskWithSubTasks,
    occurrenceDateKey: String,
    onClick: () -> Unit
) {
    val colors = SixtyTheme.colors
    val task = item.task
    val rule = task.recurrenceEnum
    val timeLabel = task.dueTime?.let { DateUtils.formatFriendlyTime(it) }.orEmpty()
    val endLabel = task.recurrenceEndDate?.let { "Ends ${DateUtils.formatFriendlyDate(it)}" }.orEmpty()
    val metaText = buildList {
        if (timeLabel.isNotEmpty()) add(timeLabel)
        add("${rule.label} · Preview")
        if (endLabel.isNotEmpty()) add(endLabel)
    }.joinToString(" · ")

    val dashBorder = colors.pillBorder
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.card.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Repeating preview: ${task.title}, ${rule.label}, ${DateUtils.formatFriendlyDate(occurrenceDateKey)}"
            }
            .testTag("calendar_projected_task_${task.id}_$occurrenceDateKey")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                    color = dashBorder,
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.cobalt.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = colors.cobalt,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.ink.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.mutedInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cobalt.copy(alpha = 0.10f)
                ) {
                    Text(
                        text = rule.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.cobalt,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthDaySummaryCard(
    dateKey: String,
    tasks: List<CalendarDisplayItem>,
    fixedEvents: List<ExternalCalendarEventEntity>,
    compact: Boolean,
    onOpenDay: () -> Unit,
    onTaskClick: (String) -> Unit
) {
    val colors = SixtyTheme.colors
    val hasItems = tasks.isNotEmpty() || fixedEvents.isNotEmpty()
    val fixedDotColor = if (colors.isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.pillBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calendar_month_day_summary")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact || !hasItems) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = DateUtils.formatFriendlyDate(dateKey),
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = colors.ink,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasItems) {
                        val parts = buildList {
                            if (tasks.isNotEmpty()) {
                                add(if (tasks.size == 1) "1 task" else "${tasks.size} tasks")
                            }
                            if (fixedEvents.isNotEmpty()) {
                                add(if (fixedEvents.size == 1) "1 fixed" else "${fixedEvents.size} fixed")
                            }
                        }
                        Text(
                            text = parts.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.mutedInk,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = onOpenDay,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_open_day_button")
                ) {
                    Text(
                        text = "Open Day",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.cobalt,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            if (hasItems && !compact) {
                val previewFixed = fixedEvents.take(1)
                val previewTasks = tasks.take((2 - previewFixed.size).coerceAtLeast(1))
                previewFixed.forEach { ev ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(fixedDotColor)
                        )
                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.ink),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (ev.isAllDay) "All day · Fixed" else "Fixed",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.mutedInk,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
                previewTasks.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onTaskClick(item.source.task.id) }
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    colors.dotFor(item.source.task.priorityEnum).takeIf {
                                        item.source.task.priorityEnum != Priority.NONE
                                    } ?: colors.cobalt
                                )
                        )
                        Text(
                            text = item.source.task.title,
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.ink),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        item.source.task.dueTime?.let { t ->
                            Text(
                                text = DateUtils.formatFriendlyTime(t),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.mutedInk,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
                val hiddenCount = (fixedEvents.size + tasks.size) - (previewFixed.size + previewTasks.size)
                if (hiddenCount > 0) {
                    Text(
                        text = "+$hiddenCount more",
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

