package com.example.ui.components

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.speech.RecognizerIntent
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.scheduling.NaturalLanguageTaskParser
import com.example.scheduling.ParsedTaskInput
import com.example.scheduling.ScheduleConfig
import com.example.ui.theme.SixtyTheme
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeQuickAddBar(
    onSubmitTask: (
        title: String,
        dueDate: String?,
        dueTime: String?,
        durationMinutes: Int,
        parsedTimeDismissed: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var inputText by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(ScheduleConfig.DEFAULT_DURATION_MINUTES) }
    var durationManuallySet by remember { mutableStateOf(false) }
    var manualDateKey by remember { mutableStateOf<String?>(null) }
    var manualTimeKey by remember { mutableStateOf<String?>(null) }
    var amPmFlipped by remember { mutableStateOf(false) }
    var stripMatchedText by remember { mutableStateOf(true) }
    var parsedDismissed by remember { mutableStateOf(false) }

    var showChipPopover by remember { mutableStateOf(false) }
    var showDurationMenu by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var customDurationInput by remember { mutableStateOf("30") }

    val parsedRaw = remember(inputText) {
        if (inputText.isBlank()) null
        else NaturalLanguageTaskParser.parse(inputText, Calendar.getInstance(), Locale.getDefault())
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
        manualDateKey != null -> manualDateKey
        !parsedDismissed -> parsed?.detectedDateKey
        else -> null
    }

    val effectiveTimeKey = when {
        manualTimeKey != null -> manualTimeKey
        !parsedDismissed -> parsed?.detectedTimeKey
        else -> null
    }

    val hasChipToDisplay = effectiveDateKey != null || effectiveTimeKey != null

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
                inputText = spoken
                parsedDismissed = false
                amPmFlipped = false
            }
        }
    }

    fun resetBar() {
        inputText = ""
        durationMinutes = ScheduleConfig.DEFAULT_DURATION_MINUTES
        durationManuallySet = false
        manualDateKey = null
        manualTimeKey = null
        amPmFlipped = false
        stripMatchedText = true
        parsedDismissed = false
        showChipPopover = false
    }

    fun submit() {
        val raw = inputText.trim()
        if (raw.isEmpty()) return
        val shouldStrip = !parsedDismissed &&
            stripMatchedText &&
            manualDateKey == null &&
            manualTimeKey == null &&
            parsed != null &&
            parsed.canStripCleanly
        val finalTitle = if (shouldStrip) parsed!!.cleanedTitle else raw
        onSubmitTask(
            finalTitle.ifBlank { raw },
            effectiveDateKey,
            effectiveTimeKey,
            effectiveDuration.coerceIn(
                ScheduleConfig.MIN_DURATION_MINUTES,
                ScheduleConfig.MAX_DURATION_MINUTES
            ),
            parsedDismissed
        )
        resetBar()
    }

    fun openDatePicker() {
        val cal = DateUtils.parseDateKey(effectiveDateKey) ?: Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                manualDateKey = DateUtils.formatDateKey(year, month, day)
                parsedDismissed = false
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun openTimePicker() {
        val (h, m) = DateUtils.parseTimeKey(effectiveTimeKey) ?: (9 to 0)
        TimePickerDialog(
            context,
            { _, hour, minute ->
                manualTimeKey = DateUtils.formatTimeKey(hour, minute)
                if (effectiveDateKey == null) {
                    manualDateKey = DateUtils.todayKey()
                }
                parsedDismissed = false
                amPmFlipped = false
            },
            h,
            m,
            use24Hour
        ).show()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.pillBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_quick_add_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Add a task (e.g. Gym tomorrow at 7pm)",
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.subtleInk),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { next ->
                            val wasEmpty = inputText.isEmpty()
                            inputText = next
                            if (wasEmpty && next.isNotEmpty()) {
                                parsedDismissed = false
                            }
                            if (next.isEmpty()) {
                                manualDateKey = null
                                manualTimeKey = null
                                amPmFlipped = false
                                durationManuallySet = false
                                parsedDismissed = false
                                showChipPopover = false
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        cursorBrush = SolidColor(colors.cobalt),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_quick_add_input")
                    )
                }

                if (speechSupported) {
                    IconButton(
                        onClick = { voiceLauncher.launch(speechIntent) },
                        modifier = Modifier.testTag("home_quick_add_mic")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Dictate task",
                            tint = colors.mutedInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (inputText.isNotBlank()) colors.cobalt else colors.canvas,
                    border = if (inputText.isNotBlank()) null else BorderStroke(1.dp, colors.pillBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = inputText.isNotBlank()) { submit() }
                        .testTag("home_quick_add_submit")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add task",
                            tint = if (inputText.isNotBlank()) Color.White else colors.subtleInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Compact row for live detected date/time chip + quick duration chip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasChipToDisplay) {
                    val todayKey = remember { DateUtils.todayKey() }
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
                        color = colors.cobalt.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.36f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showChipPopover = !showChipPopover }
                            .testTag("home_quick_add_date_chip")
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
                            if (parsed?.isAmPmAmbiguous == true && manualTimeKey == null) {
                                Text(
                                    text = "AM/PM?",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.cobalt.copy(alpha = 0.80f)
                                    )
                                )
                            }
                        }
                    }
                } else if (inputText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.canvas,
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openDatePicker() }
                            .testTag("home_quick_add_pick_date")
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
                            .testTag("home_quick_add_duration_chip")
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

            AnimatedVisibility(visible = showChipPopover && hasChipToDisplay) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.canvas,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_quick_add_chip_popover")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    .clickable { openDatePicker() }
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
                                    .clickable { openTimePicker() }
                            ) {
                                Text(
                                    text = "Edit time",
                                    style = MaterialTheme.typography.labelMedium.copy(color = colors.ink),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            if (effectiveTimeKey != null && manualTimeKey == null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.card,
                                    border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.36f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { amPmFlipped = !amPmFlipped }
                                        .testTag("home_quick_add_flip_ampm")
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

                        if (parsed != null && parsed.canStripCleanly && manualDateKey == null && manualTimeKey == null) {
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
                                    parsedDismissed = true
                                    manualDateKey = null
                                    manualTimeKey = null
                                    amPmFlipped = false
                                    showChipPopover = false
                                },
                                modifier = Modifier.testTag("home_quick_add_dismiss_date")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Keep text as literal",
                                    style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                                )
                            }
                        }
                    }
                }
            }
        }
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
