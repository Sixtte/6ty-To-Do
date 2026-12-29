package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DateUtils
import com.example.ui.theme.SixtyTheme
import java.util.Locale

private val PICKER_WEEKDAYS = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

@Composable
fun SixtyDatePickerDialog(
    initialDateKey: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onClear: (() -> Unit)? = null,
    title: String = "Select due date",
    minDateKey: String? = null,
    showShortcuts: Boolean = true,
    clearLabel: String = "Clear"
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }
    val todayKey = remember { DateUtils.todayKey() }
    val tomorrowKey = remember(todayKey) { DateUtils.plusDaysKey(todayKey, 1) }
    val nextWeekKey = remember(todayKey) { DateUtils.plusDaysKey(todayKey, 7) }

    var selectedKey by remember(initialDateKey, minDateKey) {
        val raw = initialDateKey?.takeIf { it.isNotBlank() } ?: minDateKey ?: todayKey
        val clamped = if (!minDateKey.isNullOrBlank() && raw < minDateKey) minDateKey else raw
        mutableStateOf(clamped)
    }
    var displayedMonth by remember(selectedKey) {
        mutableStateOf(DateUtils.yearMonthFromKey(selectedKey))
    }
    val gridCells = remember(displayedMonth) { DateUtils.buildMondayStartGrid(displayedMonth) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .testTag("sixty_date_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.cobalt.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        )
                        Text(
                            text = DateUtils.formatLongDate(selectedKey),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.cobalt,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }

                // Quick shortcut pills
                if (showShortcuts) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PickerShortcutPill(
                            label = "Today",
                            selected = selectedKey == todayKey,
                            onClick = {
                                selectedKey = todayKey
                                displayedMonth = DateUtils.yearMonthFromKey(todayKey)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("date_picker_today")
                        )
                        PickerShortcutPill(
                            label = "Tomorrow",
                            selected = selectedKey == tomorrowKey,
                            onClick = {
                                selectedKey = tomorrowKey
                                displayedMonth = DateUtils.yearMonthFromKey(tomorrowKey)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("date_picker_tomorrow")
                        )
                        PickerShortcutPill(
                            label = "Next week",
                            selected = selectedKey == nextWeekKey,
                            onClick = {
                                selectedKey = nextWeekKey
                                displayedMonth = DateUtils.yearMonthFromKey(nextWeekKey)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("date_picker_next_week")
                        )
                    }
                }

                // Embedded calendar card matching CalendarScreen
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.canvas,
                    border = BorderStroke(1.dp, colors.pillBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { displayedMonth = displayedMonth.plusMonths(-1) },
                                modifier = Modifier.testTag("date_picker_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Previous month",
                                    tint = colors.ink
                                )
                            }
                            DirectionalTextWipe(
                                key = displayedMonth,
                                reduceMotion = reduceMotion
                            ) {
                                Text(
                                    text = displayedMonth.formatLabel(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                )
                            }
                            IconButton(
                                onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                                modifier = Modifier.testTag("date_picker_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Next month",
                                    tint = colors.ink
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            PICKER_WEEKDAYS.forEach { day ->
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.mutedInk,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        gridCells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                week.forEach { cell ->
                                    val isSelected = cell.dateKey == selectedKey
                                    val isBeforeMin = !minDateKey.isNullOrBlank() && cell.dateKey < minDateKey
                                    val circleColor by animateColorAsState(
                                        targetValue = if (isSelected) colors.cobalt else Color.Transparent,
                                        animationSpec = tween(150),
                                        label = "pickerDayCircle"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(
                                                enabled = !isBeforeMin,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = true, color = colors.cobalt),
                                                role = Role.Button,
                                                onClick = {
                                                    selectedKey = cell.dateKey
                                                    if (!cell.isCurrentMonth) {
                                                        displayedMonth = DateUtils.yearMonthFromKey(cell.dateKey)
                                                    }
                                                }
                                            )
                                            .semantics {
                                                contentDescription = DateUtils.formatLongDate(cell.dateKey)
                                            }
                                            .testTag("date_picker_day_${cell.dateKey}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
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
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = when {
                                                        isSelected -> Color.White
                                                        isBeforeMin -> colors.subtleInk.copy(alpha = 0.45f)
                                                        !cell.isCurrentMonth -> colors.subtleInk
                                                        cell.isToday -> colors.cobalt
                                                        else -> colors.ink
                                                    },
                                                    fontWeight = if (isSelected || cell.isToday) FontWeight.Bold else FontWeight.Medium,
                                                    fontFeatureSettings = "tnum",
                                                    fontSize = 13.5.sp
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onClear != null) {
                        TextButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("date_picker_clear")
                        ) {
                            Text(clearLabel, color = colors.ragRedDot, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = colors.mutedInk)
                        }
                        Button(
                            onClick = { onConfirm(selectedKey) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.cobalt,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("date_picker_confirm")
                        ) {
                            Text("Set date", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SixtyTimePickerDialog(
    initialTimeKey: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onClear: (() -> Unit)? = null
) {
    val colors = SixtyTheme.colors
    val initial = remember(initialTimeKey) { DateUtils.parseTimeKey(initialTimeKey) ?: (9 to 0) }
    var hour24 by remember(initialTimeKey) { mutableIntStateOf(initial.first) }
    var minute by remember(initialTimeKey) { mutableIntStateOf(initial.second) }

    val isPm = hour24 >= 12
    val displayHour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }

    fun setHour12(h12: Int, pm: Boolean) {
        hour24 = when {
            pm && h12 == 12 -> 12
            pm -> h12 + 12
            !pm && h12 == 12 -> 0
            else -> h12
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 380.dp)
                .testTag("sixty_time_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.cobalt.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Select due time",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        )
                        Text(
                            text = DateUtils.formatFriendlyTime(DateUtils.formatTimeKey(hour24, minute)),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.cobalt,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }

                // Hour : Minute + AM/PM stepper surface
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.canvas,
                    border = BorderStroke(1.dp, colors.pillBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeStepperColumn(
                            value = String.format(Locale.US, "%02d", displayHour12),
                            label = "Hour",
                            onIncrement = {
                                val next = if (displayHour12 == 12) 1 else displayHour12 + 1
                                setHour12(next, isPm)
                            },
                            onDecrement = {
                                val prev = if (displayHour12 == 1) 12 else displayHour12 - 1
                                setHour12(prev, isPm)
                            },
                            upTestTag = "time_picker_hour_up",
                            downTestTag = "time_picker_hour_down"
                        )

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.displaySmall.copy(
                                color = colors.mutedInk,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        TimeStepperColumn(
                            value = String.format(Locale.US, "%02d", minute),
                            label = "Min",
                            onIncrement = { minute = (minute + 1) % 60 },
                            onDecrement = { minute = if (minute == 0) 59 else minute - 1 },
                            upTestTag = "time_picker_min_up",
                            downTestTag = "time_picker_min_down"
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        // Stacked AM / PM toggle
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AmPmChip(
                                label = "AM",
                                selected = !isPm,
                                onClick = { if (isPm) setHour12(displayHour12, pm = false) },
                                testTag = "time_picker_am"
                            )
                            AmPmChip(
                                label = "PM",
                                selected = isPm,
                                onClick = { if (!isPm) setHour12(displayHour12, pm = true) },
                                testTag = "time_picker_pm"
                            )
                        }
                    }
                }

                // Quick minute chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 15, 30, 45).forEach { m ->
                        PickerShortcutPill(
                            label = String.format(Locale.US, ":%02d", m),
                            selected = minute == m,
                            onClick = { minute = m },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("time_picker_min_$m")
                        )
                    }
                }

                // Footer actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onClear != null) {
                        TextButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("time_picker_clear")
                        ) {
                            Text("Clear", color = colors.ragRedDot, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = colors.mutedInk)
                        }
                        Button(
                            onClick = { onConfirm(DateUtils.formatTimeKey(hour24, minute)) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.cobalt,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("time_picker_confirm")
                        ) {
                            Text("Set time", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    value: String,
    label: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    upTestTag: String,
    downTestTag: String
) {
    val colors = SixtyTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onIncrement,
            modifier = Modifier.testTag(upTestTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Increase $label",
                tint = colors.cobalt,
                modifier = Modifier.size(28.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            border = BorderStroke(1.2.dp, colors.cobalt.copy(alpha = 0.28f)),
            modifier = Modifier.width(74.dp)
        ) {
            Box(
                modifier = Modifier.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = colors.ink,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
        IconButton(
            onClick = onDecrement,
            modifier = Modifier.testTag(downTestTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Decrease $label",
                tint = colors.cobalt,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun AmPmChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = SixtyTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.cobalt else colors.card,
        border = if (selected) null else BorderStroke(1.dp, colors.pillBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) Color.White else colors.ink,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            )
        }
    }
}

@Composable
private fun PickerShortcutPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.cobalt else colors.canvas,
        border = if (selected) null else BorderStroke(1.dp, colors.pillBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) Color.White else colors.ink,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }
    }
}
