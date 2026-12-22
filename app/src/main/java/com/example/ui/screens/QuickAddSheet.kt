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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.ReminderOffset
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
        recurrence: RecurrenceRule
    ) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val colors = SixtyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleFocus = remember { FocusRequester() }

    val todayKey = remember { DateUtils.todayKey() }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(preferences.defaultPriority) }
    var categoryId by remember {
        mutableStateOf(
            preselectedCategoryId
                ?: preferences.lastUsedCategoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
        )
    }
    var dueDate by remember { mutableStateOf(preselectedDateKey) }
    var dueTime by remember { mutableStateOf<String?>(null) }
    var reminderOffset by remember { mutableStateOf<Int?>(preferences.defaultReminderOffsetMins) }
    var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }
    var keepOpenForBatch by remember { mutableStateOf(false) }
    var batchAddedCount by remember { mutableIntStateOf(0) }

    var showCreateCatDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRecurrenceMenu by remember { mutableStateOf(false) }

    var subTaskDraft by remember { mutableStateOf("") }
    val subTasks = remember { mutableStateListOf<String>() }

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
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick Add",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = colors.ink)
                        )
                        if (batchAddedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.ragGreenFill,
                                border = BorderStroke(1.dp, colors.ragGreenBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.ragGreenDot, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "$batchAddedCount added",
                                        style = MaterialTheme.typography.labelSmall.copy(color = colors.ragInk, fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Priority.entries.forEach { p ->
                        val selected = priority == p
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) colors.fillFor(p) else colors.canvas,
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) colors.dotFor(p) else colors.pillBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { priority = p }
                                .testTag("quick_add_priority_${p.dbValue}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(colors.dotFor(p))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = p.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) colors.ragInk else colors.ink,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                }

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

                if (subTasks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        subTasks.forEachIndexed { idx, s ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("• $s", style = MaterialTheme.typography.bodyMedium.copy(color = colors.ink), modifier = Modifier.weight(1f))
                                IconButton(onClick = { subTasks.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove sub-task", tint = colors.mutedInk, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = subTaskDraft,
                        onValueChange = { subTaskDraft = it },
                        placeholder = { Text("Add sub-task (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_subtask_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (subTaskDraft.isNotBlank()) {
                                subTasks.add(subTaskDraft.trim())
                                subTaskDraft = ""
                            }
                        },
                        enabled = subTaskDraft.isNotBlank()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add sub-task", tint = colors.cobalt)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category", style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk))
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.canvas,
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showDatePicker = true }
                            .testTag("quick_add_date_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = dueDate?.let { DateUtils.formatFriendlyDate(it) } ?: "Due date",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (dueDate != null) colors.ink else colors.mutedInk,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.canvas,
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showTimePicker = true }
                            .testTag("quick_add_time_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = dueTime?.let { DateUtils.formatFriendlyTime(it) } ?: "Due time",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (dueTime != null) colors.ink else colors.mutedInk,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Box {
                        val isRepeating = recurrence != RecurrenceRule.NONE
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isRepeating) colors.cobalt else colors.canvas,
                            border = BorderStroke(1.dp, if (isRepeating) colors.cobalt else colors.pillBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showRecurrenceMenu = true }
                                .testTag("quick_add_repeat_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = if (isRepeating) {
                                        "Repeat: ${recurrence.label}"
                                    } else {
                                        "Set repeat schedule"
                                    },
                                    tint = if (isRepeating) Color.White else colors.cobalt,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showRecurrenceMenu,
                            onDismissRequest = { showRecurrenceMenu = false },
                            containerColor = colors.card
                        ) {
                            RecurrenceRule.entries.forEach { rule ->
                                val selected = recurrence == rule
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = rule.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = if (selected) colors.cobalt else colors.ink,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    },
                                    trailingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = colors.cobalt,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        recurrence = rule
                                        if (rule != RecurrenceRule.NONE && dueDate == null) {
                                            dueDate = todayKey
                                        }
                                        showRecurrenceMenu = false
                                    },
                                    modifier = Modifier.testTag("quick_add_repeat_${rule.dbValue}")
                                )
                            }
                        }
                    }
                }

                if (dueTime != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(18.dp))
                        ReminderOffset.entries.forEach { preset ->
                            SelectablePill(
                                label = preset.label,
                                selected = reminderOffset == preset.minutes,
                                onClick = {
                                    if (preset.minutes != null) onRequestNotificationPermission()
                                    reminderOffset = preset.minutes
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.card)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Keep open to add more",
                        style = MaterialTheme.typography.labelLarge.copy(color = colors.mutedInk)
                    )
                    Switch(
                        checked = keepOpenForBatch,
                        onCheckedChange = { keepOpenForBatch = it },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = colors.cobalt,
                            checkedThumbColor = Color.White
                        ),
                        modifier = Modifier.testTag("quick_add_keep_open_switch")
                    )
                }

                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val allSubs = if (subTaskDraft.isNotBlank()) subTasks + subTaskDraft.trim() else subTasks.toList()
                            onCreateTask(
                                title.trim(),
                                categoryId,
                                priority,
                                description.trim().ifEmpty { null },
                                dueDate,
                                dueTime,
                                if (dueTime != null) reminderOffset else null,
                                allSubs,
                                recurrence
                            )
                            if (keepOpenForBatch) {
                                title = ""
                                description = ""
                                subTaskDraft = ""
                                subTasks.clear()
                                batchAddedCount += 1
                                titleFocus.requestFocus()
                            } else {
                                onDismiss()
                            }
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_save_button")
                ) {
                    Text(
                        text = if (keepOpenForBatch) "Add & continue" else "Add task",
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        SixtyDatePickerDialog(
            initialDateKey = dueDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dueDate = picked
                showDatePicker = false
            },
            onClear = if (dueDate != null) {
                {
                    dueDate = null
                    dueTime = null
                    showDatePicker = false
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
