package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.ExternalCalendarEventEntity
import com.example.data.Priority
import com.example.data.TaskEntity
import com.example.data.TaskWithSubTasks
import com.example.scheduling.DayScheduleItem
import com.example.scheduling.FreeGap
import com.example.scheduling.ParsedTaskInput
import com.example.scheduling.ScheduleConfig
import com.example.scheduling.ScheduleEngine
import com.example.ui.components.parseCategoryColor
import com.example.ui.theme.SixtyTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private sealed interface TimelineRow {
    val key: String
    val sortMinute: Int

    data class EarlierTodayRow(val endMinute: Int) : TimelineRow {
        override val key: String = "earlier_today"
        override val sortMinute: Int = -1
    }

    data class NowIndicatorRow(val minute: Int) : TimelineRow {
        override val key: String = "now_indicator"
        override val sortMinute: Int = minute
    }

    data class TaskBlockRow(val item: DayScheduleItem.TaskItem) : TimelineRow {
        override val key: String = item.id
        override val sortMinute: Int = item.startMinute
    }

    data class FixedBlockRow(val item: DayScheduleItem.FixedEventItem) : TimelineRow {
        override val key: String = item.id
        override val sortMinute: Int = item.startMinute
    }

    data class FreeGapRow(val gap: FreeGap) : TimelineRow {
        override val key: String = "gap_${gap.dateKey}_${gap.startMinute}_${gap.endMinute}"
        override val sortMinute: Int = gap.startMinute
    }
}

@Composable
fun DayScheduleTimeline(
    selectedDateKey: String,
    activeTasks: List<TaskWithSubTasks>,
    completedTasks: List<TaskWithSubTasks>,
    externalEvents: List<ExternalCalendarEventEntity>,
    categories: List<CategoryEntity>,
    onSelectDate: (String) -> Unit,
    onTaskClick: (String) -> Unit,
    onPlanItClick: (TaskEntity) -> Unit,
    onAddTaskInSlot: (dateKey: String, startTimeKey: String, durationMinutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val todayKey = remember { DateUtils.todayKey() }
    val isToday = selectedDateKey == todayKey
    val nowCalendar = remember { Calendar.getInstance() }
    val nowMinutes = nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
    val categoryById = remember(categories) { categories.associateBy { it.id } }

    val weekDays = remember(selectedDateKey) { ScheduleEngine.weekDaysForDate(selectedDateKey) }
    val combinedTasks = remember(activeTasks, completedTasks, selectedDateKey) {
        val activeOnDay = activeTasks.filter { it.task.dueDate == selectedDateKey }
        val completedOnDay = completedTasks.filter { it.task.dueDate == selectedDateKey }
        activeOnDay + completedOnDay
    }
    val dayBusyDates = remember(activeTasks, externalEvents, weekDays) {
        val dates = mutableSetOf<String>()
        activeTasks.forEach { it.task.dueDate?.let(dates::add) }
        externalEvents.forEach { dates.add(it.dateKey) }
        dates
    }

    val snapshot = remember(selectedDateKey, combinedTasks, externalEvents) {
        ScheduleEngine.buildDaySchedule(
            dateKey = selectedDateKey,
            tasks = combinedTasks,
            externalEvents = externalEvents
        )
    }

    val timelineRows = remember(snapshot, isToday, nowMinutes) {
        val rows = mutableListOf<TimelineRow>()
        if (isToday && nowMinutes > snapshot.windowStartMinute) {
            rows.add(TimelineRow.EarlierTodayRow(nowMinutes.coerceAtMost(snapshot.windowEndMinute)))
        }
        snapshot.timedItems.forEach { item ->
            when (item) {
                is DayScheduleItem.TaskItem -> rows.add(TimelineRow.TaskBlockRow(item))
                is DayScheduleItem.FixedEventItem -> rows.add(TimelineRow.FixedBlockRow(item))
            }
        }
        snapshot.freeGaps.forEach { gap ->
            rows.add(TimelineRow.FreeGapRow(gap))
        }
        if (isToday) {
            rows.add(TimelineRow.NowIndicatorRow(nowMinutes))
        }
        rows.sortedWith(
            compareBy<TimelineRow> { it.sortMinute }
                .thenBy {
                    when (it) {
                        is TimelineRow.EarlierTodayRow -> 0
                        is TimelineRow.NowIndicatorRow -> 1
                        is TimelineRow.FixedBlockRow -> 2
                        is TimelineRow.TaskBlockRow -> 3
                        is TimelineRow.FreeGapRow -> 4
                    }
                }
        )
    }

    val listState = rememberLazyListState()
    LaunchedEffect(selectedDateKey, isToday) {
        if (isToday) {
            val nowIdx = timelineRows.indexOfFirst { it is TimelineRow.NowIndicatorRow }
            if (nowIdx > 1) {
                listState.scrollToItem((nowIdx - 1).coerceAtLeast(0))
            }
        }
    }

    val remainingLabel = when {
        snapshot.remainingTaskCount == 0 -> "All clear ${if (isToday) "today" else "this day"}"
        isToday -> "${snapshot.remainingTaskCount} to go today"
        else -> "${snapshot.remainingTaskCount} scheduled"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("day_schedule_timeline"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact 7-day horizontal date picker strip (Mon-Sun)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onSelectDate(DateUtils.plusDaysKey(selectedDateKey, -7)) },
                        modifier = Modifier.testTag("day_strip_prev_week")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous week",
                            tint = colors.mutedInk
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dayLetterFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
                        weekDays.forEach { dayKey ->
                            val cal = DateUtils.parseDateKey(dayKey)
                            val dowLabel = cal?.let { dayLetterFmt.format(it.time).take(1) } ?: "•"
                            val dayNum = cal?.get(Calendar.DAY_OF_MONTH)?.toString() ?: ""
                            val isSelected = dayKey == selectedDateKey
                            val isDayToday = dayKey == todayKey
                            val hasItems = dayKey in dayBusyDates

                            Column(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isSelected -> colors.cobalt
                                            isDayToday -> colors.cobalt.copy(alpha = 0.10f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onSelectDate(dayKey) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("day_strip_$dayKey"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = dowLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else colors.mutedInk
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = dayNum,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (isSelected) Color.White else if (isDayToday) colors.cobalt else colors.ink,
                                        fontWeight = if (isSelected || isDayToday) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                !hasItems -> Color.Transparent
                                                isSelected -> Color.White.copy(alpha = 0.85f)
                                                else -> colors.cobalt.copy(alpha = 0.6f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { onSelectDate(DateUtils.plusDaysKey(selectedDateKey, 7)) },
                        modifier = Modifier.testTag("day_strip_next_week")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next week",
                            tint = colors.mutedInk
                        )
                    }
                }
            }
        }

        // Remaining counter & window summary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = remainingLabel,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = colors.ink,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.testTag("day_remaining_counter")
            )
            Text(
                text = "${formatMinute(snapshot.windowStartMinute, use24Hour)}–${formatMinute(snapshot.windowEndMinute, use24Hour)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.mutedInk,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // All-day Fixed Google Calendar events
            if (snapshot.allDayFixedEvents.isNotEmpty()) {
                item(key = "all_day_fixed") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "All day",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        snapshot.allDayFixedEvents.forEach { fixed ->
                            FixedEventBlockCard(
                                item = fixed,
                                use24Hour = use24Hour,
                                onOpenLink = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Untimed tasks due on this day
            if (snapshot.untimedTasks.isNotEmpty()) {
                item(key = "untimed_tasks") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Unscheduled today",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.mutedInk,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            snapshot.untimedTasks.forEach { tws ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.canvas)
                                        .clickable { onTaskClick(tws.task.id) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tws.task.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = colors.ink,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = ScheduleConfig.formatDuration(tws.task.safeDurationMinutes),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.mutedInk,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.cobalt.copy(alpha = 0.12f))
                                            .border(1.dp, colors.cobalt.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                                            .clickable { onPlanItClick(tws.task) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Plan it",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.cobalt,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hourly timeline rows
            timelineRows.forEach { row ->
                item(key = row.key) {
                    when (row) {
                        is TimelineRow.EarlierTodayRow -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.mutedFillFor(Priority.NONE).copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Earlier today",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = colors.subtleInk,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = "${formatMinute(snapshot.windowStartMinute, use24Hour)}–${formatMinute(row.endMinute, use24Hour)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.subtleInk,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }

                        is TimelineRow.NowIndicatorRow -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .testTag("day_now_indicator"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.cobalt
                                ) {
                                    Text(
                                        text = formatMinute(row.minute, use24Hour),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                HorizontalDivider(
                                    color = colors.cobalt,
                                    thickness = 1.5.dp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is TimelineRow.TaskBlockRow -> {
                            val task = row.item.task
                            val category = task.categoryId?.let { categoryById[it] }
                            val catColor = parseCategoryColor(category?.colorHex, colors.cobalt)
                            val fillColor = colors.fillFor(task.priorityEnum)
                            val borderColor = if (task.priorityEnum == Priority.NONE) {
                                catColor.copy(alpha = 0.35f)
                            } else {
                                colors.borderFor(task.priorityEnum)
                            }
                            val textInk = if (task.priorityEnum == Priority.NONE) colors.ink else colors.ragInk

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = fillColor,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onTaskClick(task.id) }
                                    .testTag("timeline_task_${task.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(catColor)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = textInk,
                                                fontWeight = FontWeight.Medium,
                                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(formatMinute(row.item.startMinute, use24Hour))
                                                append("–")
                                                append(formatMinute(row.item.endMinute, use24Hour))
                                                append(" · ")
                                                append(ScheduleConfig.formatDuration(task.safeDurationMinutes))
                                                if (task.priorityEnum != Priority.NONE) {
                                                    append(" · ")
                                                    append(task.priorityEnum.label)
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = textInk.copy(alpha = 0.78f),
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onTaskClick(task.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit ${task.title}",
                                            tint = textInk.copy(alpha = 0.65f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        is TimelineRow.FixedBlockRow -> {
                            FixedEventBlockCard(
                                item = row.item,
                                use24Hour = use24Hour,
                                onOpenLink = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                            )
                        }

                        is TimelineRow.FreeGapRow -> {
                            val gap = row.gap
                            val startKey = DateUtils.formatTimeKey(gap.startMinute / 60, gap.startMinute % 60)
                            val suggestedDuration = minOf(
                                ScheduleConfig.DEFAULT_DURATION_MINUTES,
                                gap.durationMinutes
                            ).coerceAtLeast(ScheduleConfig.MIN_DURATION_MINUTES)

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.card.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAddTaskInSlot(gap.dateKey, startKey, suggestedDuration)
                                    }
                                    .testTag("timeline_free_gap_${gap.startMinute}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${formatMinute(gap.startMinute, use24Hour)} · Free · ${ScheduleConfig.formatDuration(gap.durationMinutes)}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = colors.mutedInk,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = colors.cobalt,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Add task",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.cobalt,
                                                fontWeight = FontWeight.SemiBold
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

@Composable
private fun FixedEventBlockCard(
    item: DayScheduleItem.FixedEventItem,
    use24Hour: Boolean,
    onOpenLink: (String) -> Unit
) {
    val colors = SixtyTheme.colors
    val cardBg = if (colors.isDark) Color(0xFF282026) else Color(0xFFEDE4E8)
    val borderCol = if (colors.isDark) Color(0xFF4A3B44) else Color(0xFFCABBC2)
    val ink = if (colors.isDark) Color(0xFFEDE4E8) else Color(0xFF33262E)
    val link = item.event.htmlLink

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!link.isNullOrBlank()) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenLink(link) }
                } else {
                    Modifier
                }
            )
            .testTag("timeline_fixed_${item.event.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Fixed calendar event",
                tint = ink.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = ink,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isAllDay) {
                        "All day · Fixed"
                    } else {
                        "${formatMinute(item.startMinute, use24Hour)}–${formatMinute(item.endMinute, use24Hour)} · Fixed"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ink.copy(alpha = 0.72f),
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            if (!link.isNullOrBlank()) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = "Open in Google Calendar",
                    tint = ink.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatMinute(minute: Int, use24Hour: Boolean): String {
    val safe = minute.coerceIn(0, 24 * 60)
    if (safe == 24 * 60) return if (use24Hour) "24:00" else "12:00 AM"
    val timeKey = DateUtils.formatTimeKey(safe / 60, safe % 60)
    return ParsedTaskInput.formatTimeLabel(timeKey, use24Hour)
}
