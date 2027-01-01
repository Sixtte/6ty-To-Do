package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.ReminderOffset
import com.example.scheduling.NaturalLanguageTaskParser
import com.example.scheduling.ScheduleConfig
import com.example.ui.components.SixtyDatePickerDialog
import com.example.ui.components.SixtyTimePickerDialog
import com.example.ui.components.categoryIconVector
import com.example.ui.components.parseCategoryColor
import com.example.ui.theme.SixtyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    categories: List<CategoryEntity>,
    preferences: AppPreferences,
    preselectedCategoryId: String?,
    preselectedDateKey: String?,
    preselectedPriority: Priority? = null,
    preselectedTimeKey: String? = null,
    preselectedDurationMinutes: Int = ScheduleConfig.DEFAULT_DURATION_MINUTES,
    onDismiss: () -> Unit,
    onCreateCategoryInline: (String, (CategoryEntity) -> Unit) -> Unit,
    onCreateTask: (
        title: String,
        categoryId: String?,
        priority: Priority,
        description: String?,
        dueDate: String?,
        dueTime: String?,
        reminderOffsetMins: Int?,
        subTasks: List<String>,
        recurrence: RecurrenceRule,
        recurrenceEndDate: String?,
        durationMinutes: Int
    ) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val colors = SixtyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleFocus = remember { FocusRequester() }
    val todayKey = remember { DateUtils.todayKey() }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(preselectedPriority ?: preferences.defaultPriority) }
    var categoryId by remember {
        mutableStateOf(
            preselectedCategoryId
                ?: preferences.lastUsedCategoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
        )
    }
    var dueDate by remember { mutableStateOf(preselectedDateKey) }
    var dueTime by remember { mutableStateOf(preselectedTimeKey) }
    var durationMinutes by remember {
        mutableStateOf(
            preselectedDurationMinutes.coerceIn(
                ScheduleConfig.MIN_DURATION_MINUTES,
                ScheduleConfig.MAX_DURATION_MINUTES
            )
        )
    }
    var reminderOffset by remember { mutableStateOf<Int?>(preferences.defaultReminderOffsetMins) }
    var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }
    var recurrenceEndDate by remember { mutableStateOf<String?>(null) }

    var showCreateCatDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var dismissedParsedSignature by remember { mutableStateOf<String?>(null) }

    val parsedPreview = remember(title) {
        NaturalLanguageTaskParser.parse(title)
    }
    val showNlHint = parsedPreview != null &&
        parsedPreview.hasAnything &&
        dueDate == preselectedDateKey &&
        dueTime == preselectedTimeKey &&
        dismissedParsedSignature != parsedPreview.matchedPhrases.joinToString("|")

    val hasSchedule = dueDate != null || dueTime != null || recurrence != RecurrenceRule.NONE || durationMinutes != ScheduleConfig.DEFAULT_DURATION_MINUTES

    val scheduleSummary = remember(dueDate, dueTime, recurrence, recurrenceEndDate, reminderOffset, durationMinutes) {
        buildList {
            dueDate?.let { add(DateUtils.formatFriendlyDate(it)) }
            dueTime?.let { add(DateUtils.formatFriendlyTime(it)) }
            add(ScheduleConfig.formatDuration(durationMinutes))
            if (recurrence != RecurrenceRule.NONE) {
                val endLabel = recurrenceEndDate?.let { " until ${DateUtils.formatFriendlyDate(it)}" } ?: ""
                add("${recurrence.label}$endLabel")
            }
            if (dueTime != null && reminderOffset != null) {
                add(ReminderOffset.formatCustom(reminderOffset))
            }
        }.joinToString(" · ")
    }

    LaunchedEffect(Unit) {
        titleFocus.requestFocus()
    }

    val previewTint by animateColorAsState(
        targetValue = colors.fillFor(priority),
        animationSpec = tween(200),
        label = "quickAddTint"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Add",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = previewTint,
                        border = BorderStroke(1.dp, colors.borderFor(priority))
                    ) {
                        Text(
                            text = priority.label,
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.ragInk),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // 1. Task name
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("What needs doing?") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocus)
                        .testTag("quick_add_title_input")
                )

                if (showNlHint && parsedPreview != null) {
                    val hintLabel = buildList {
                        parsedPreview.detectedDateKey?.let { add(DateUtils.formatFriendlyDate(it)) }
                        parsedPreview.detectedTimeKey?.let { add(DateUtils.formatFriendlyTime(it)) }
                        parsedPreview.detectedDurationMinutes?.let { add(ScheduleConfig.formatDuration(it)) }
                    }.joinToString(" · ")
                    if (hintLabel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.cobalt.copy(alpha = if (colors.isDark) 0.22f else 0.10f),
                                border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        parsedPreview.detectedDateKey?.let { dueDate = it }
                                        parsedPreview.detectedTimeKey?.let { dueTime = it }
                                        parsedPreview.detectedDurationMinutes?.let { durationMinutes = it }
                                        title = parsedPreview.cleanedTitle.ifBlank { title }
                                    }
                                    .testTag("quick_add_nl_apply_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = colors.cobalt,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Use $hintLabel",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = colors.ink,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                            TextButton(
                                onClick = { dismissedParsedSignature = parsedPreview.matchedPhrases.joinToString("|") }
                            ) {
                                Text("Ignore", color = colors.mutedInk)
                            }
                        }
                    }
                }

                // 2. Priority
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Priority.entries.forEach { p ->
                        val selected = priority == p
                        val isNone = p == Priority.NONE
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                selected && isNone -> colors.pillBorder.copy(alpha = if (colors.isDark) 0.45f else 0.55f)
                                selected -> colors.fillFor(p)
                                else -> colors.canvas
                            },
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = when {
                                    selected && isNone -> colors.ink
                                    selected -> colors.dotFor(p)
                                    else -> colors.pillBorder
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { priority = p }
                                .testTag("quick_add_priority_${p.dbValue}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isNone) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(colors.dotFor(p))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = p.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected && !isNone) colors.ragInk else colors.ink,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                }

                // 3. Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("Description (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_description_input")
                )

                // 4. Category
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = categoryId == cat.id
                            val tagColor = parseCategoryColor(cat.colorHex, colors.cobalt)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) colors.cobalt else colors.canvas,
                                border = BorderStroke(1.dp, if (selected) colors.cobalt else colors.pillBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { categoryId = cat.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!cat.iconName.isNullOrBlank()) {
                                        Icon(
                                            imageVector = categoryIconVector(cat.iconOption),
                                            contentDescription = null,
                                            tint = if (selected) Color.White else tagColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else if (!cat.colorHex.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) Color.White else tagColor)
                                        )
                                    }
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = if (selected) Color.White else colors.ink
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        SelectablePill(
                            label = "None",
                            selected = categoryId == null,
                            onClick = { categoryId = null }
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cobalt.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showCreateCatDialog = true }
                                .testTag("quick_add_new_category")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New", style = MaterialTheme.typography.labelLarge.copy(color = colors.cobalt))
                            }
                        }
                    }
                }

                // Compact summary chip only when user has set a date, time, or repeat
                if (hasSchedule && scheduleSummary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cobalt.copy(alpha = if (colors.isDark) 0.20f else 0.10f),
                        border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showScheduleDialog = true }
                            .testTag("quick_add_schedule_summary")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 11.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = colors.cobalt,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = scheduleSummary,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.ink,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = {
                                    dueDate = null
                                    dueTime = null
                                    recurrence = RecurrenceRule.NONE
                                    recurrenceEndDate = null
                                },
                                modifier = Modifier.testTag("quick_add_clear_schedule")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear schedule",
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.card)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Singular calendar icon consolidating due date, time, repeat & reminder
                Surface(
                    shape = CircleShape,
                    color = if (hasSchedule) colors.cobalt else colors.canvas,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasSchedule) colors.cobalt else colors.pillBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { showScheduleDialog = true }
                        .testTag("quick_add_schedule_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = if (hasSchedule) {
                                "Schedule: $scheduleSummary"
                            } else {
                                "Set due date, time, and repeat"
                            },
                            tint = if (hasSchedule) Color.White else colors.cobalt,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateTask(
                                title.trim(),
                                categoryId,
                                priority,
                                description.ifBlank { null },
                                dueDate,
                                dueTime,
                                if (dueTime != null) reminderOffset else null,
                                emptyList(),
                                recurrence,
                                if (recurrence != RecurrenceRule.NONE) recurrenceEndDate else null,
                                durationMinutes
                            )
                            onDismiss()
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_save_button")
                ) {
                    Text(
                        text = "Add task",
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }

    if (showScheduleDialog) {
        QuickAddScheduleDialog(
            dueDate = dueDate,
            dueTime = dueTime,
            durationMinutes = durationMinutes,
            recurrence = recurrence,
            recurrenceEndDate = recurrenceEndDate,
            reminderOffset = reminderOffset,
            onDismiss = { showScheduleDialog = false },
            onPickDate = { showDatePicker = true },
            onPickTime = { showTimePicker = true },
            onSelectDuration = { durationMinutes = it },
            onPickEndDate = { showEndDatePicker = true },
            onClearEndDate = { recurrenceEndDate = null },
            onSelectRecurrence = { rule ->
                recurrence = rule
                if (rule == RecurrenceRule.NONE) {
                    recurrenceEndDate = null
                } else if (dueDate == null) {
                    dueDate = todayKey
                }
            },
            onSelectReminder = { offset ->
                if (offset != null) onRequestNotificationPermission()
                reminderOffset = offset
            },
            onClearAll = if (hasSchedule) {
                {
                    dueDate = null
                    dueTime = null
                    recurrence = RecurrenceRule.NONE
                    recurrenceEndDate = null
                }
            } else null
        )
    }

    if (showDatePicker) {
        SixtyDatePickerDialog(
            initialDateKey = dueDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dueDate = picked
                if (recurrenceEndDate != null && recurrenceEndDate!! < picked) {
                    recurrenceEndDate = null
                }
                showDatePicker = false
            },
            onClear = if (dueDate != null) {
                {
                    dueDate = null
                    dueTime = null
                    recurrenceEndDate = null
                    showDatePicker = false
                }
            } else null
        )
    }

    if (showEndDatePicker) {
        SixtyDatePickerDialog(
            initialDateKey = recurrenceEndDate ?: dueDate ?: todayKey,
            title = "Repeat ends on",
            minDateKey = dueDate ?: todayKey,
            showShortcuts = false,
            clearLabel = "Never",
            onDismiss = { showEndDatePicker = false },
            onConfirm = { picked ->
                recurrenceEndDate = picked
                showEndDatePicker = false
            },
            onClear = if (recurrenceEndDate != null) {
                {
                    recurrenceEndDate = null
                    showEndDatePicker = false
                }
            } else null
        )
    }

    if (showTimePicker) {
        SixtyTimePickerDialog(
            initialTimeKey = dueTime,
            onDismiss = { showTimePicker = false },
            onConfirm = { picked ->
                dueTime = picked
                if (dueDate == null) dueDate = todayKey
                showTimePicker = false
            },
            onClear = if (dueTime != null) {
                {
                    dueTime = null
                    showTimePicker = false
                }
            } else null
        )
    }

    if (showCreateCatDialog) {
        CreateCategoryDialog(
            onDismiss = { showCreateCatDialog = false },
            onCreate = { name ->
                onCreateCategoryInline(name) { created ->
                    categoryId = created.id
                }
                showCreateCatDialog = false
            }
        )
    }
}

@Composable
private fun QuickAddScheduleDialog(
    dueDate: String?,
    dueTime: String?,
    durationMinutes: Int,
    recurrence: RecurrenceRule,
    recurrenceEndDate: String?,
    reminderOffset: Int?,
    onDismiss: () -> Unit,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
    onSelectDuration: (Int) -> Unit,
    onPickEndDate: () -> Unit,
    onClearEndDate: () -> Unit,
    onSelectRecurrence: (RecurrenceRule) -> Unit,
    onSelectReminder: (Int?) -> Unit,
    onClearAll: (() -> Unit)?
) {
    val colors = SixtyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.ink,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("quick_add_schedule_dialog"),
        title = {
            Text(
                text = "Schedule & Repeat",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, color = colors.ink)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScheduleOptionRow(
                    icon = Icons.Rounded.CalendarToday,
                    label = "Due date",
                    value = dueDate?.let { DateUtils.formatFriendlyDate(it) } ?: "Not set",
                    hasValue = dueDate != null,
                    testTag = "quick_add_date_button",
                    onClick = onPickDate
                )

                ScheduleOptionRow(
                    icon = Icons.Rounded.Schedule,
                    label = "Due time",
                    value = dueTime?.let { DateUtils.formatFriendlyTime(it) } ?: "Not set",
                    hasValue = dueTime != null,
                    testTag = "quick_add_time_button",
                    onClick = onPickTime
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Duration",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.mutedInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScheduleConfig.DURATION_PRESETS.forEach { preset ->
                            SelectablePill(
                                label = ScheduleConfig.formatDuration(preset),
                                selected = durationMinutes == preset,
                                onClick = { onSelectDuration(preset) },
                                modifier = Modifier.testTag("quick_add_duration_$preset")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Repeat",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.mutedInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecurrenceRule.entries.forEach { rule ->
                            SelectablePill(
                                label = rule.label,
                                selected = recurrence == rule,
                                onClick = { onSelectRecurrence(rule) },
                                modifier = Modifier.testTag("quick_add_repeat_${rule.dbValue}")
                            )
                        }
                    }

                    if (recurrence != RecurrenceRule.NONE) {
                        Spacer(modifier = Modifier.height(4.dp))
                        ScheduleOptionRow(
                            icon = Icons.Rounded.Repeat,
                            label = "Repeat ends",
                            value = recurrenceEndDate?.let { "On ${DateUtils.formatFriendlyDate(it)}" } ?: "Never",
                            hasValue = recurrenceEndDate != null,
                            testTag = "quick_add_repeat_end_button",
                            onClick = onPickEndDate
                        )
                        if (recurrenceEndDate != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SelectablePill(
                                    label = "Never",
                                    selected = false,
                                    onClick = onClearEndDate,
                                    modifier = Modifier.testTag("quick_add_repeat_end_never")
                                )
                                SelectablePill(
                                    label = "Ends ${DateUtils.formatFriendlyDate(recurrenceEndDate)}",
                                    selected = true,
                                    onClick = onPickEndDate,
                                    modifier = Modifier.testTag("quick_add_repeat_end_date")
                                )
                            }
                        }
                    }
                }

                if (dueTime != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = colors.cobalt,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Reminder",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.mutedInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReminderOffset.entries.forEach { preset ->
                                SelectablePill(
                                    label = preset.label,
                                    selected = reminderOffset == preset.minutes,
                                    onClick = { onSelectReminder(preset.minutes) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                modifier = Modifier.testTag("quick_add_schedule_done")
            ) {
                Text("Done", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            if (onClearAll != null) {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("quick_add_schedule_clear")
                ) {
                    Text("Clear", color = colors.mutedInk)
                }
            }
        }
    )
}

@Composable
private fun ScheduleOptionRow(
    icon: ImageVector,
    label: String,
    value: String,
    hasValue: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = SixtyTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.canvas,
        border = BorderStroke(1.dp, if (hasValue) colors.cobalt.copy(alpha = 0.4f) else colors.pillBorder),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.cobalt,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(color = colors.mutedInk)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (hasValue) colors.ink else colors.subtleInk,
                        fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.subtleInk,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
