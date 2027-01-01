package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.GCalSyncState
import com.example.data.PreferredWindow
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.ReminderOffset
import com.example.data.SixtyRepository
import com.example.data.SubTaskEntity
import com.example.data.TaskEntity
import com.example.data.TaskWithSubTasks
import com.example.scheduling.ScheduleConfig
import com.example.ui.components.SixtyDatePickerDialog
import com.example.ui.components.SixtyTimePickerDialog
import com.example.ui.theme.SixtyTheme

@Composable
fun TaskDetailScreen(
    taskWithSubTasks: TaskWithSubTasks,
    categories: List<CategoryEntity>,
    onBack: () -> Unit,
    onUpdateTask: (TaskEntity) -> Unit,
    onCompleteToggle: (TaskEntity) -> Unit,
    onDeleteTask: (TaskWithSubTasks) -> Unit,
    onCreateCategoryInline: (String, (CategoryEntity) -> Unit) -> Unit,
    onAddSubTask: (String, String) -> Unit,
    onToggleSubTask: (SubTaskEntity) -> Unit,
    onRenameSubTask: (SubTaskEntity, String) -> Unit,
    onDeleteSubTask: (String) -> Unit,
    onReorderSubTasks: (List<SubTaskEntity>) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = SixtyTheme.colors
    val task = taskWithSubTasks.task
    val orderedSubs = taskWithSubTasks.orderedSubTasks

    var titleText by remember(task.id) { mutableStateOf(task.title) }
    var descText by remember(task.id) { mutableStateOf(task.description.orEmpty()) }
    var newSubTaskText by remember { mutableStateOf("") }
    var editingSubTask by remember { mutableStateOf<SubTaskEntity?>(null) }
    var showCreateCategory by remember { mutableStateOf(false) }
    var showCustomReminderDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRecurrenceMenu by remember { mutableStateOf(false) }

    val morphBg by animateColorAsState(
        targetValue = colors.fillFor(task.priorityEnum),
        animationSpec = tween(durationMillis = 280),
        label = "detailMorphBg"
    )
    val morphBorder by animateColorAsState(
        targetValue = colors.borderFor(task.priorityEnum),
        animationSpec = tween(durationMillis = 280),
        label = "detailMorphBorder"
    )

    fun persistEdits() {
        val cleanTitle = titleText.trim().ifEmpty { task.title }
        val cleanDesc = SixtyRepository.normalizeDescriptionPreservingLines(descText)
        if (cleanTitle != task.title || cleanDesc != SixtyRepository.normalizeDescriptionPreservingLines(task.description)) {
            onUpdateTask(task.copy(title = cleanTitle, description = cleanDesc))
        }
    }

    fun openDatePicker() {
        showDatePicker = true
    }

    fun openTimePicker() {
        showTimePicker = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 680.dp)
            .testTag("task_detail_root")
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
                    onClick = {
                        persistEdits()
                        onBack()
                    },
                    modifier = Modifier.testTag("detail_back_button")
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
                text = "Task Details",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
            )

            Surface(
                shape = CircleShape,
                color = colors.card,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.pillBorder)
            ) {
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("detail_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete task",
                        tint = colors.ragRedDot,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = morphBg,
                border = BorderStroke(1.2.dp, morphBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Checkbox) {
                                    persistEdits()
                                    onCompleteToggle(task)
                                    onBack()
                                }
                                .testTag("detail_checkbox"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (task.isCompleted) colors.ragInk else Color.Transparent)
                                    .border(1.8.dp, colors.ragInk.copy(alpha = 0.72f), RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (task.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = morphBg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        BasicTextField(
                            value = titleText,
                            onValueChange = {
                                titleText = it
                                if (it.isNotBlank()) onUpdateTask(task.copy(title = it))
                            },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                color = colors.ragInk,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            cursorBrush = SolidColor(colors.cobalt),
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 2.dp)
                                .testTag("detail_title_input")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Priority.entries.forEach { priority ->
                            val selected = task.priorityEnum == priority
                            val isNone = priority == Priority.NONE
                            val pillBg = if (selected) {
                                if (colors.isDark) Color.White else colors.ink
                            } else {
                                colors.card.copy(alpha = if (colors.isDark) 0.55f else 0.78f)
                            }
                            val pillFg = if (selected) {
                                if (colors.isDark) colors.canvas else Color.White
                            } else {
                                colors.ink
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = pillBg,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) pillBg else colors.borderFor(priority)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(role = Role.RadioButton) {
                                        onUpdateTask(task.copy(priority = priority.dbValue))
                                    }
                                    .testTag("detail_priority_${priority.dbValue}")
                                    .semantics { contentDescription = priority.a11yLabel }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (!isNone) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(colors.dotFor(priority))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = priority.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = pillFg,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.ragInk.copy(alpha = 0.14f))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        if (descText.isEmpty()) {
                            Text(
                                text = "Add notes or description…",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.ragInk.copy(alpha = 0.52f)
                                )
                            )
                        }
                        BasicTextField(
                            value = descText,
                            onValueChange = {
                                descText = it
                                onUpdateTask(
                                    task.copy(
                                        description = SixtyRepository.normalizeDescriptionPreservingLines(it)
                                    )
                                )
                            },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.ragInk.copy(alpha = 0.88f)
                            ),
                            cursorBrush = SolidColor(colors.cobalt),
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_description_input")
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sub-tasks", style = MaterialTheme.typography.titleSmall.copy(color = colors.ink))
                        if (orderedSubs.isNotEmpty()) {
                            Text(
                                text = "${orderedSubs.count { it.isCompleted }} / ${orderedSubs.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.mutedInk,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    orderedSubs.forEachIndexed { idx, sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(role = Role.Checkbox) { onToggleSubTask(sub) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (sub.isCompleted) colors.cobalt else Color.Transparent)
                                        .border(
                                            1.6.dp,
                                            if (sub.isCompleted) colors.cobalt else colors.subtleInk,
                                            RoundedCornerShape(6.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (sub.isCompleted) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (sub.isCompleted) colors.mutedInk else colors.ink,
                                    textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { editingSubTask = sub }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                            if (idx > 0) {
                                IconButton(
                                    onClick = {
                                        val mutable = orderedSubs.toMutableList()
                                        val item = mutable.removeAt(idx)
                                        mutable.add(idx - 1, item)
                                        onReorderSubTasks(mutable)
                                    }
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move sub-task up", tint = colors.mutedInk, modifier = Modifier.size(17.dp))
                                }
                            }
                            if (idx < orderedSubs.lastIndex) {
                                IconButton(
                                    onClick = {
                                        val mutable = orderedSubs.toMutableList()
                                        val item = mutable.removeAt(idx)
                                        mutable.add(idx + 1, item)
                                        onReorderSubTasks(mutable)
                                    }
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move sub-task down", tint = colors.mutedInk, modifier = Modifier.size(17.dp))
                                }
                            }
                            IconButton(onClick = { onDeleteSubTask(sub.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Delete sub-task", tint = colors.mutedInk, modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubTaskText,
                            onValueChange = { newSubTaskText = it },
                            placeholder = { Text("Add a sub-task…") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_new_subtask_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newSubTaskText.isNotBlank()) {
                                    onAddSubTask(task.id, newSubTaskText)
                                    newSubTaskText = ""
                                }
                            },
                            enabled = newSubTaskText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("detail_add_subtask_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add sub-task")
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Category", style = MaterialTheme.typography.titleSmall.copy(color = colors.ink))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            SelectablePill(
                                label = cat.name,
                                selected = task.categoryId == cat.id,
                                onClick = { onUpdateTask(task.copy(categoryId = cat.id)) }
                            )
                        }
                        SelectablePill(
                            label = "None",
                            selected = task.categoryId == null,
                            onClick = { onUpdateTask(task.copy(categoryId = null)) }
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cobalt.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showCreateCategory = true }
                                .testTag("detail_new_category_chip")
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
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { openDatePicker() }
                                        .padding(vertical = 8.dp)
                                        .testTag("detail_due_date_row")
                                ) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(19.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Due Date", style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk))
                                        Text(
                                            text = if (!task.dueDate.isNullOrBlank()) {
                                                DateUtils.formatLongDate(task.dueDate)
                                            } else {
                                                "No date set"
                                            },
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = if (task.dueDate != null) colors.ink else colors.mutedInk,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }
                                if (task.dueDate != null) {
                                    IconButton(
                                        onClick = {
                                            onUpdateTask(task.copy(dueDate = null, dueTime = null, reminderOffsetMins = null))
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear due date", tint = colors.mutedInk, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { openTimePicker() }
                                        .padding(vertical = 8.dp)
                                        .testTag("detail_due_time_row")
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(19.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Due Time (optional)", style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk))
                                        Text(
                                            text = if (!task.dueTime.isNullOrBlank()) {
                                                DateUtils.formatFriendlyTime(task.dueTime)
                                            } else {
                                                "Add time for reminder"
                                            },
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = if (task.dueTime != null) colors.ink else colors.mutedInk,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }
                                if (task.dueTime != null) {
                                    IconButton(onClick = { onUpdateTask(task.copy(dueTime = null, reminderOffsetMins = null)) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear due time", tint = colors.mutedInk, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        // Recurrence icon button sitting beside Due Date / Due Time
                        Box {
                            val isRepeating = task.recurrenceEnum != RecurrenceRule.NONE
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isRepeating) colors.cobalt else colors.canvas,
                                    border = BorderStroke(1.dp, if (isRepeating) colors.cobalt else colors.pillBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { showRecurrenceMenu = true }
                                        .testTag("detail_repeat_button")
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Repeat,
                                            contentDescription = if (isRepeating) {
                                                "Repeat: ${task.recurrenceEnum.label}"
                                            } else {
                                                "Set repeat schedule"
                                            },
                                            tint = if (isRepeating) Color.White else colors.cobalt,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                if (isRepeating) {
                                    Text(
                                        text = task.recurrenceEnum.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.cobalt,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showRecurrenceMenu,
                                onDismissRequest = { showRecurrenceMenu = false },
                                containerColor = colors.card
                            ) {
                                RecurrenceRule.entries.forEach { rule ->
                                    val selected = task.recurrenceEnum == rule
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = rule.label,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = if (selected) colors.cobalt else colors.ink,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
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
                                            val updatedDate = if (rule != RecurrenceRule.NONE && task.dueDate == null) {
                                                DateUtils.todayKey()
                                            } else {
                                                task.dueDate
                                            }
                                            val updatedAnchor = if (rule == RecurrenceRule.MONTHLY) {
                                                DateUtils.dayOfMonthFromKey(updatedDate)
                                            } else null
                                            val updatedEndDate = if (rule == RecurrenceRule.NONE) {
                                                null
                                            } else {
                                                task.recurrenceEndDate?.takeIf { end -> updatedDate == null || end >= updatedDate }
                                            }
                                            onUpdateTask(
                                                task.copy(
                                                    recurrence = rule.dbValue,
                                                    dueDate = updatedDate,
                                                    recurrenceAnchorDay = updatedAnchor,
                                                    recurrenceEndDate = updatedEndDate
                                                )
                                            )
                                            showRecurrenceMenu = false
                                        },
                                        modifier = Modifier.testTag("detail_repeat_${rule.dbValue}")
                                    )
                                }
                            }
                        }
                    }

                    if (task.recurrenceEnum != RecurrenceRule.NONE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.canvas)
                                .border(1.dp, colors.pillBorder, RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button) { showEndDatePicker = true }
                                .padding(start = 12.dp, end = if (task.recurrenceEndDate != null) 4.dp else 12.dp, top = 8.dp, bottom = 8.dp)
                                .testTag("detail_repeat_end_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = colors.cobalt,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Repeat ends:",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.mutedInk,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = task.recurrenceEndDate?.let { DateUtils.formatFriendlyDate(it) } ?: "Never",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (task.recurrenceEndDate != null) colors.cobalt else colors.ink,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (task.recurrenceEndDate != null) {
                                IconButton(
                                    onClick = { onUpdateTask(task.copy(recurrenceEndDate = null)) },
                                    modifier = Modifier.testTag("detail_clear_repeat_end")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Repeat forever",
                                        tint = colors.mutedInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Duration",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.mutedInk,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ScheduleConfig.DURATION_PRESETS.forEach { preset ->
                                val selected = task.safeDurationMinutes == preset
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) colors.cobalt else colors.canvas,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) colors.cobalt else colors.pillBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onUpdateTask(task.copy(durationMinutes = preset))
                                        }
                                        .testTag("detail_duration_$preset")
                                ) {
                                    Text(
                                        text = ScheduleConfig.formatDuration(preset),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selected) Color.White else colors.ink,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Preferred window",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.mutedInk,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PreferredWindow.entries.forEach { window ->
                                val selected = task.preferredWindowEnum == window
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) colors.cobalt.copy(alpha = 0.14f) else colors.canvas,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) colors.cobalt else colors.pillBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onUpdateTask(task.copy(preferredWindow = window.dbValue))
                                        }
                                        .testTag("detail_window_${window.dbValue}")
                                ) {
                                    Text(
                                        text = window.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selected) colors.cobalt else colors.ink,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!task.dueTime.isNullOrBlank()) {
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = colors.cobalt, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Remind me: ${ReminderOffset.formatCustom(task.reminderOffsetMins)}",
                                style = MaterialTheme.typography.titleSmall.copy(color = colors.ink)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReminderOffset.entries.forEach { preset ->
                                SelectablePill(
                                    label = preset.label,
                                    selected = task.reminderOffsetMins == preset.minutes,
                                    onClick = {
                                        if (preset.minutes != null) onRequestNotificationPermission()
                                        onUpdateTask(task.copy(reminderOffsetMins = preset.minutes))
                                    }
                                )
                            }
                            val isCustom = task.reminderOffsetMins != null &&
                                ReminderOffset.entries.none { it.minutes == task.reminderOffsetMins }
                            SelectablePill(
                                label = "Custom…",
                                selected = isCustom,
                                onClick = { showCustomReminderDialog = true }
                            )
                        }
                    }

                    val syncState = task.gcalSyncStateEnum
                    if (syncState == GCalSyncState.SYNCED || syncState == GCalSyncState.PENDING_UPSERT) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val isSynced = syncState == GCalSyncState.SYNCED
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSynced) colors.ragGreenMuted else colors.cobalt.copy(alpha = 0.10f),
                            modifier = Modifier.testTag("detail_gcal_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSynced) Icons.Rounded.EventAvailable else Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = if (isSynced) colors.ragGreenDot else colors.cobalt,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isSynced) "Synced to Google Calendar" else "Pending Google Calendar sync",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSynced) colors.ragGreenDot else colors.cobalt,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        SixtyDatePickerDialog(
            initialDateKey = task.dueDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                val nextAnchor = if (task.recurrenceEnum == RecurrenceRule.MONTHLY) {
                    DateUtils.dayOfMonthFromKey(picked)
                } else null
                val nextEnd = task.recurrenceEndDate?.takeIf { it >= picked }
                onUpdateTask(
                    task.copy(
                        dueDate = picked,
                        recurrenceAnchorDay = nextAnchor,
                        recurrenceEndDate = nextEnd
                    )
                )
                showDatePicker = false
            },
            onClear = if (task.dueDate != null) {
                {
                    onUpdateTask(
                        task.copy(
                            dueDate = null,
                            dueTime = null,
                            reminderOffsetMins = null,
                            recurrenceEndDate = null,
                            recurrenceAnchorDay = null
                        )
                    )
                    showDatePicker = false
                }
            } else null
        )
    }

    if (showEndDatePicker) {
        val minKey = task.dueDate ?: DateUtils.todayKey()
        SixtyDatePickerDialog(
            initialDateKey = task.recurrenceEndDate ?: minKey,
            title = "Repeat ends on",
            minDateKey = minKey,
            showShortcuts = false,
            clearLabel = "Never",
            onDismiss = { showEndDatePicker = false },
            onConfirm = { picked ->
                onUpdateTask(task.copy(recurrenceEndDate = picked))
                showEndDatePicker = false
            },
            onClear = if (task.recurrenceEndDate != null) {
                {
                    onUpdateTask(task.copy(recurrenceEndDate = null))
                    showEndDatePicker = false
                }
            } else null
        )
    }

    if (showTimePicker) {
        SixtyTimePickerDialog(
            initialTimeKey = task.dueTime,
            onDismiss = { showTimePicker = false },
            onConfirm = { picked ->
                val dateKey = task.dueDate ?: DateUtils.todayKey()
                onUpdateTask(task.copy(dueDate = dateKey, dueTime = picked))
                showTimePicker = false
            },
            onClear = if (task.dueTime != null) {
                {
                    onUpdateTask(task.copy(dueTime = null, reminderOffsetMins = null))
                    showTimePicker = false
                }
            } else null
        )
    }

    if (showCreateCategory) {
        CreateCategoryDialog(
            onDismiss = { showCreateCategory = false },
            onCreate = { name ->
                onCreateCategoryInline(name) { created ->
                    onUpdateTask(task.copy(categoryId = created.id))
                }
                showCreateCategory = false
            }
        )
    }

    editingSubTask?.let { sub ->
        var text by remember(sub.id) { mutableStateOf(sub.title) }
        AlertDialog(
            onDismissRequest = { editingSubTask = null },
            containerColor = colors.card,
            titleContentColor = colors.ink,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit sub-task", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameSubTask(sub, text)
                        editingSubTask = null
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingSubTask = null }) { Text("Cancel", color = colors.mutedInk) }
            }
        )
    }

    if (showCustomReminderDialog) {
        var minsText by remember { mutableStateOf((task.reminderOffsetMins ?: 30).toString()) }
        AlertDialog(
            onDismissRequest = { showCustomReminderDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.ink,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Custom reminder", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = minsText,
                    onValueChange = { minsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Minutes before due time") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val mins = minsText.toIntOrNull()?.coerceIn(0, 10080)
                        if (mins != null) {
                            onRequestNotificationPermission()
                            onUpdateTask(task.copy(reminderOffsetMins = mins))
                        }
                        showCustomReminderDialog = false
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White)
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomReminderDialog = false }) { Text("Cancel", color = colors.mutedInk) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.card,
            titleContentColor = colors.ink,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete task?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "\"${task.title}\" and any scheduled reminder will be removed.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.mutedInk)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteTask(taskWithSubTasks)
                        onBack()
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.ragRedDot, contentColor = Color.White),
                    modifier = Modifier.testTag("detail_confirm_delete_button")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = colors.mutedInk) }
            }
        )
    }
}

@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.cobalt else colors.canvas,
        border = if (selected) null else BorderStroke(1.dp, colors.pillBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) Color.White else colors.ink,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}
