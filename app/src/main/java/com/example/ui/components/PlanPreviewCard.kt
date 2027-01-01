package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.DateUtils
import com.example.scheduling.PlanProposal
import com.example.scheduling.ScheduleConfig
import com.example.ui.theme.SixtyTheme
import java.util.Calendar

@Composable
fun PlanPreviewDialog(
    proposal: PlanProposal,
    onAccept: () -> Unit,
    onNextSlot: () -> Unit,
    onAdjust: (dateKey: String, startMinute: Int, durationMinutes: Int) -> Unit,
    onCancel: () -> Unit
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    var showAdjustControls by remember(proposal.taskId) { mutableStateOf(false) }

    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("plan_preview_card")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = proposal.taskTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.ink,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 2
                    )
                    Text(
                        text = "Proposed: ${proposal.formatWindow(use24Hour = use24Hour)}",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.cobalt,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.testTag("plan_preview_window")
                    )
                    Text(
                        text = "Duration: ${ScheduleConfig.formatDuration(proposal.durationMinutes)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colors.mutedInk,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                if (proposal.conflictSummary != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.ragAmberMuted,
                        border = BorderStroke(1.dp, colors.ragAmberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = colors.ragAmberDot,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = proposal.conflictSummary,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.ragInk)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showAdjustControls) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.canvas)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cal = DateUtils.parseDateKey(proposal.dateKey) ?: Calendar.getInstance()
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            onAdjust(
                                                DateUtils.formatDateKey(y, m, d),
                                                proposal.startMinute,
                                                proposal.durationMinutes
                                            )
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.pillBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = DateUtils.formatFriendlyDate(proposal.dateKey),
                                    style = MaterialTheme.typography.labelMedium.copy(color = colors.ink),
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            onAdjust(
                                                proposal.dateKey,
                                                h * 60 + m,
                                                proposal.durationMinutes
                                            )
                                        },
                                        proposal.startMinute / 60,
                                        proposal.startMinute % 60,
                                        use24Hour
                                    ).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.pillBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = proposal.startTimeKey,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = colors.ink,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScheduleConfig.DURATION_PRESETS.forEach { mins ->
                                val selected = proposal.durationMinutes == mins
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) colors.cobalt.copy(alpha = 0.14f) else colors.card,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) colors.cobalt else colors.pillBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onAdjust(proposal.dateKey, proposal.startMinute, mins)
                                        }
                                ) {
                                    Text(
                                        text = ScheduleConfig.formatDurationCompact(mins),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) colors.cobalt else colors.ink,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Four explicit actions: Accept, Next slot, Adjust, Cancel
                Button(
                    onClick = onAccept,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cobalt,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_preview_accept")
                ) {
                    Text(
                        text = "Accept",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onNextSlot,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("plan_preview_next_slot")
                    ) {
                        Text(
                            text = "Next slot",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.ink)
                        )
                    }
                    OutlinedButton(
                        onClick = { showAdjustControls = !showAdjustControls },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("plan_preview_adjust")
                    ) {
                        Text(
                            text = "Adjust",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.ink)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("plan_preview_cancel")
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                        )
                    }
                }
            }
        }
    }
}
