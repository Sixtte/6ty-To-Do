package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.ReminderOffset
import com.example.scheduling.NaturalLanguageTaskParser
import com.example.scheduling.ParsedTaskInput
import com.example.scheduling.ScheduleConfig
import com.example.ui.components.SixtyDatePickerDialog
import com.example.ui.components.SixtyTimePickerDialog
import com.example.ui.components.categoryIconVector
import com.example.ui.components.parseCategoryColor
import com.example.ui.theme.SixtyTheme
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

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
    val context = LocalContext.current
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }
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
    var manualDateSet by remember { mutableStateOf(preselectedDateKey != null) }
    var manualTimeSet by remember { mutableStateOf(preselectedTimeKey != null) }
    var durationMinutes by remember {
        mutableStateOf(
            preselectedDurationMinutes.coerceIn(
                ScheduleConfig.MIN_DURATION_MINUTES,
                ScheduleConfig.MAX_DURATION_MINUTES
            )
        )
    }
    var durationManuallySet by remember { mutableStateOf(preselectedDurationMinutes != ScheduleConfig.DEFAULT_DURATION_MINUTES) }
    var reminderOffset by remember { mutableStateOf<Int?>(preferences.defaultReminderOffsetMins) }
    var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }
    var recurrenceEndDate by remember { mutableStateOf<String?>(null) }

    var showCreateCatDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var amPmFlipped by remember { mutableStateOf(false) }
    var stripMatchedText by remember { mutableStateOf(true) }
    var parsedDismissed by remember { mutableStateOf(false) }
    var showChipPopover by remember { mutableStateOf(false) }
    var showDurationMenu by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var customDurationInput by remember { mutableStateOf(durationMinutes.toString()) }

    val parsedRaw = remember(title) {
        if (title.isBlank()) null
        else NaturalLanguageTaskParser.parse(title, Calendar.getInstance(), Locale.getDefault())
    }
    val parsed = remember(parsedRaw, amPmFlipped) {
        if (parsedRaw != null && amPmFlipped && parsedRaw.detectedTimeKey != null) {
            NaturalLanguageTaskParser.flipAmPm(parsedRaw)
        } else {
            parsedRaw
        }
    }

    val effectiveDuration = when {
        durationManuallySet -> durationMinutes
        !parsedDismissed && parsed?.detectedDurationMinutes != null -> parsed.detectedDurationMinutes
        else -> durationMinutes
    }
    val effectiveDateKey = when {
        manualDateSet -> dueDate
        !parsedDismissed -> parsed?.detectedDateKey ?: dueDate
        else -> dueDate
    }
    val effectiveTimeKey = when {
        manualTimeSet -> dueTime
        !parsedDismissed -> parsed?.detectedTimeKey ?: dueTime
        else -> dueTime
    }
    val hasLiveNlChip = !parsedDismissed &&
        parsed != null &&
        ((!manualDateSet && parsed.detectedDateKey != null) ||
            (!manualTimeSet && parsed.detectedTimeKey != null))

    val speechIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a task")
        }
    }
    val speechSupported = remember(context) {
        runCatching {
            speechIntent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
    }
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                title = spoken
                parsedDismissed = false
                amPmFlipped = false
            }
        }
    }

    val hasSchedule = effectiveDateKey != null || effectiveTimeKey != null || recurrence != RecurrenceRule.NONE || effectiveDuration != ScheduleConfig.DEFAULT_DURATION_MINUTES

    val scheduleSummary = remember(effectiveDateKey, effectiveTimeKey, recurrence, recurrenceEndDate, reminderOffset, effectiveDuration) {
        buildList {
            effectiveDateKey?.let { add(DateUtils.formatFriendlyDate(it)) }
            effectiveTimeKey?.let { add(DateUtils.formatFriendlyTime(it)) }
            add(ScheduleConfig.formatDuration(effectiveDuration))
            if (recurrence != RecurrenceRule.NONE) {
                val endLabel = recurrenceEndDate?.let { " until ${DateUtils.formatFriendlyDate(it)}" } ?: ""
                add("${recurrence.label}$endLabel")
            }
            if (effectiveTimeKey != null && reminderOffset != null) {
                add(ReminderOffset.formatCustom(reminderOffset))
            }
        }.joinToString(" · ")
    }

    // Wait for the bottom sheet entrance animation to settle before opening the soft keyboard
    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue }
            .first { it == SheetValue.Expanded }
        delay(120)
        runCatching { titleFocus.requestFocus() }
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

                // 1. Task name + optional voice dictation
                OutlinedTextField(
                    value = title,
                    onValueChange = { next ->
                        val wasEmpty = title.isEmpty()
                        title = next
                        if (wasEmpty && next.isNotEmpty()) {
                            parsedDismissed = false
                        }
                        if (next.isEmpty()) {
                            amPmFlipped = false
                            parsedDismissed = false
                            showChipPopover = false
                        }
                    },
                    placeholder = { Text("What needs doing? (e.g. Gym tomorrow 7pm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    trailingIcon = if (speechSupported) {
                        {
                            IconButton(
                                onClick = { voiceLauncher.launch(speechIntent) },
                                modifier = Modifier.testTag("quick_add_mic_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Dictate task",
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocus)
                        .testTag("quick_add_title_input")
                )

                // Live detected natural-language date/time chip + quick duration picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasLiveNlChip || effectiveDateKey != null || effectiveTimeKey != null) {
                        val chipText = buildString {
                            if (effectiveDateKey != null) {
                                append(ParsedTaskInput.formatDateLabel(effectiveDateKey, todayKey))
                            }
                            if (effectiveTimeKey != null) {
                                if (isNotEmpty()) append(", ")
                                append(ParsedTaskInput.formatTimeLabel(effectiveTimeKey, use24Hour))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cobalt.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                            border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.36f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showChipPopover = !showChipPopover }
                                .testTag("quick_add_nl_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.cobalt,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = chipText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = colors.cobalt,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1
                                )
                                if (hasLiveNlChip && parsed.isAmPmAmbiguous && !manualTimeSet) {
                                    Text(
                                        text = "AM/PM?",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.cobalt.copy(alpha = 0.80f)
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.canvas,
                            border = BorderStroke(1.dp, colors.pillBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showDatePicker = true }
                                .testTag("quick_add_pick_date_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Date",
                                    style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                                )
                            }
                        }
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.canvas,
                            border = BorderStroke(1.dp, colors.pillBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showDurationMenu = true }
                                .testTag("quick_add_duration_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = ScheduleConfig.formatDuration(effectiveDuration),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = colors.ink,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showDurationMenu,
                            onDismissRequest = { showDurationMenu = false },
                            modifier = Modifier.background(colors.card)
                        ) {
                            ScheduleConfig.DURATION_PRESETS.forEach { mins ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = ScheduleConfig.formatDuration(mins),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = if (effectiveDuration == mins) colors.cobalt else colors.ink,
                                                fontWeight = if (effectiveDuration == mins) FontWeight.SemiBold else FontWeight.Normal,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    },
                                    onClick = {
                                        durationMinutes = mins
                                        durationManuallySet = true
                                        showDurationMenu = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Custom…",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.mutedInk)
                                    )
                                },
                                onClick = {
                                    customDurationInput = effectiveDuration.toString()
                                    showDurationMenu = false
                                    showCustomDurationDialog = true
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showChipPopover && (hasLiveNlChip || effectiveDateKey != null || effectiveTimeKey != null)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.canvas,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_add_chip_popover")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.card,
                                    border = BorderStroke(1.dp, colors.pillBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showDatePicker = true }
                                ) {
                                    Text(
                                        text = "Edit date",
                                        style = MaterialTheme.typography.labelMedium.copy(color = colors.ink),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.card,
                                    border = BorderStroke(1.dp, colors.pillBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showTimePicker = true }
                                ) {
                                    Text(
                                        text = "Edit time",
                                        style = MaterialTheme.typography.labelMedium.copy(color = colors.ink),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                if (effectiveTimeKey != null && !manualTimeSet && parsed?.detectedTimeKey != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.card,
                                        border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.36f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { amPmFlipped = !amPmFlipped }
                                            .testTag("quick_add_flip_ampm")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                tint = colors.cobalt,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "AM/PM",
                                                style = MaterialTheme.typography.labelMedium.copy(color = colors.cobalt)
                                            )
                                        }
                                    }
                                }
                            }

                            if (parsed != null && parsed.canStripCleanly && !manualDateSet && !manualTimeSet) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Save title as \"${parsed.cleanedTitle}\"",
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = stripMatchedText,
                                        onCheckedChange = { stripMatchedText = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = colors.cobalt
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        if (hasLiveNlChip) {
                                            parsedDismissed = true
                                            amPmFlipped = false
                                        } else {
                                            dueDate = null
                                            dueTime = null
                                            manualDateSet = false
                                            manualTimeSet = false
                                        }
                                        showChipPopover = false
                                    },
                                    modifier = Modifier.testTag("quick_add_dismiss_nl")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = colors.mutedInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (hasLiveNlChip) "Keep text as literal" else "Clear date & time",
                                        style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                                    )
                                }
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
                                    manualDateSet = false
                                    manualTimeSet = false
                                    parsedDismissed = true
                                    recurrence = RecurrenceRule.NONE
                                    recurrenceEndDate = null
                                    showChipPopover = false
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
                        val raw = title.trim()
                        if (raw.isNotEmpty()) {
                            val shouldStrip = !parsedDismissed &&
                                stripMatchedText &&
                                !manualDateSet &&
                                !manualTimeSet &&
                                parsed != null &&
                                parsed.canStripCleanly
                            val finalTitle = if (shouldStrip) parsed.cleanedTitle.ifBlank { raw } else raw
                            onCreateTask(
                                finalTitle,
                                categoryId,
                                priority,
                                description.ifBlank { null },
                                effectiveDateKey,
                                effectiveTimeKey,
                                if (effectiveTimeKey != null) reminderOffset else null,
                                emptyList(),
                                recurrence,
                                if (recurrence != RecurrenceRule.NONE) recurrenceEndDate else null,
                                effectiveDuration.coerceIn(
                                    ScheduleConfig.MIN_DURATION_MINUTES,
                                    ScheduleConfig.MAX_DURATION_MINUTES
                                )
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
            dueDate = effectiveDateKey,
            dueTime = effectiveTimeKey,
            durationMinutes = effectiveDuration,
            recurrence = recurrence,
            recurrenceEndDate = recurrenceEndDate,
            reminderOffset = reminderOffset,
            onDismiss = { showScheduleDialog = false },
            onPickDate = { showDatePicker = true },
            onPickTime = { showTimePicker = true },
            onSelectDuration = {
                durationMinutes = it
                durationManuallySet = true
            },
            onPickEndDate = { showEndDatePicker = true },
            onClearEndDate = { recurrenceEndDate = null },
            onSelectRecurrence = { rule ->
                recurrence = rule
                if (rule == RecurrenceRule.NONE) {
                    recurrenceEndDate = null
                } else if (effectiveDateKey == null) {
                    dueDate = todayKey
                    manualDateSet = true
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
                    manualDateSet = false
                    manualTimeSet = false
                    parsedDismissed = true
                    recurrence = RecurrenceRule.NONE
                    recurrenceEndDate = null
                    showChipPopover = false
                }
            } else null
        )
    }

    if (showDatePicker) {
        SixtyDatePickerDialog(
            initialDateKey = effectiveDateKey,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dueDate = picked
                manualDateSet = true
                if (recurrenceEndDate != null && recurrenceEndDate!! < picked) {
                    recurrenceEndDate = null
                }
                showDatePicker = false
            },
            onClear = if (effectiveDateKey != null) {
                {
                    dueDate = null
                    dueTime = null
                    manualDateSet = false
                    manualTimeSet = false
                    parsedDismissed = true
                    recurrenceEndDate = null
                    showChipPopover = false
                    showDatePicker = false
                }
            } else null
        )
    }

    if (showEndDatePicker) {
        SixtyDatePickerDialog(
            initialDateKey = recurrenceEndDate ?: effectiveDateKey ?: todayKey,
            title = "Repeat ends on",
            minDateKey = effectiveDateKey ?: todayKey,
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
            initialTimeKey = effectiveTimeKey,
            onDismiss = { showTimePicker = false },
            onConfirm = { picked ->
                dueTime = picked
                manualTimeSet = true
                amPmFlipped = false
                if (effectiveDateKey == null) {
                    dueDate = todayKey
                    manualDateSet = true
                }
                showTimePicker = false
            },
            onClear = if (effectiveTimeKey != null) {
                {
                    dueTime = null
                    manualTimeSet = false
                    amPmFlipped = false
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

    if (showCustomDurationDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDurationDialog = false },
            containerColor = colors.card,
            title = {
                Text(
                    text = "Custom duration",
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.ink)
                )
            },
            text = {
                OutlinedTextField(
                    value = customDurationInput,
                    onValueChange = { raw -> customDurationInput = raw.filter(Char::isDigit).take(3) },
                    label = { Text("Minutes (5–720)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsedMins = customDurationInput.toIntOrNull()
                        if (parsedMins != null) {
                            durationMinutes = parsedMins.coerceIn(
                                ScheduleConfig.MIN_DURATION_MINUTES,
                                ScheduleConfig.MAX_DURATION_MINUTES
                            )
                            durationManuallySet = true
                        }
                        showCustomDurationDialog = false
                    }
                ) {
                    Text("Set", color = colors.cobalt, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDurationDialog = false }) {
                    Text("Cancel", color = colors.mutedInk)
                }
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
