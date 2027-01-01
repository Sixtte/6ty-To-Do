package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.ReminderOffset
import com.example.data.SwipeAction
import com.example.data.ThemeMode
import com.example.ui.HomeUiState
import com.example.ui.screens.SelectablePill
import com.example.ui.theme.SixtyTheme

enum class HubSettingsSheet {
    APPEARANCE,
    REMINDERS,
    DEFAULTS_SWIPE,
    GOOGLE_CALENDAR,
    BACKUP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HubSheetContainer(
    title: String,
    subtitle: String? = null,
    testTag: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = SixtyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun HubAppearanceSheet(
    currentMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    HubSheetContainer(
        title = "Appearance",
        subtitle = "Choose how Sydue looks across your device",
        testTag = "hub_sheet_appearance",
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                SelectablePill(
                    label = mode.label,
                    selected = currentMode == mode,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_mode_${mode.dbValue}")
                )
            }
        }
    }
}

@Composable
fun HubRemindersSheet(
    state: HomeUiState,
    notificationsGranted: Boolean,
    onSetDefaultReminderOffset: (Int?) -> Unit,
    onSetPushRemindersEnabled: (Boolean) -> Unit,
    onSetJournalReminderEnabled: (Boolean) -> Unit,
    onOpenJournalTimePicker: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SixtyTheme.colors
    val remindersEnabled = state.preferences.pushRemindersEnabled
    val journalReminderEnabled = state.preferences.journalReminderEnabled
    val reminderTimeLabel = remember(state.preferences.journalReminderTime) {
        DateUtils.formatFriendlyTime(state.preferences.journalReminderTime)
            .ifBlank { state.preferences.journalReminderTime }
    }

    HubSheetContainer(
        title = "Reminders",
        subtitle = "Task alerts and your daily gratitude check-in",
        testTag = "hub_sheet_reminders",
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = if (remindersEnabled && notificationsGranted) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsOff
                        },
                        contentDescription = null,
                        tint = if (remindersEnabled && notificationsGranted) colors.cobalt else colors.mutedInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Local Push Reminders",
                            style = MaterialTheme.typography.bodyLarge.copy(color = colors.ink)
                        )
                        Text(
                            text = when {
                                !remindersEnabled -> "Off • Reminder alerts muted"
                                notificationsGranted -> "On • Reminder alerts enabled"
                                else -> "Permission needed for alerts"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                        )
                    }
                }
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            onSetPushRemindersEnabled(false)
                        } else if (notificationsGranted) {
                            onSetPushRemindersEnabled(true)
                        } else {
                            onRequestNotificationPermission()
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.cobalt,
                        checkedBorderColor = colors.cobalt,
                        uncheckedThumbColor = colors.mutedInk,
                        uncheckedTrackColor = colors.canvas,
                        uncheckedBorderColor = colors.pillBorder
                    ),
                    modifier = Modifier.testTag("hub_push_reminders_switch")
                )
            }

            if (remindersEnabled && !notificationsGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onRequestNotificationPermission) {
                        Text("Allow notifications", color = colors.cobalt, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Default task reminder",
                    style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderOffset.entries.forEach { preset ->
                        SelectablePill(
                            label = preset.label,
                            selected = state.preferences.defaultReminderOffsetMins == preset.minutes,
                            onClick = { onSetDefaultReminderOffset(preset.minutes) }
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Daily journal reminder",
                        style = MaterialTheme.typography.bodyLarge.copy(color = colors.ink)
                    )
                    Text(
                        text = when {
                            !journalReminderEnabled -> "Off • No daily nudge"
                            notificationsGranted -> "Reminding daily at $reminderTimeLabel"
                            else -> "Permission needed for daily alert"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                    )
                }
                Switch(
                    checked = journalReminderEnabled,
                    onCheckedChange = { enabled ->
                        onSetJournalReminderEnabled(enabled)
                        if (enabled && !notificationsGranted) {
                            onRequestNotificationPermission()
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.cobalt,
                        checkedBorderColor = colors.cobalt,
                        uncheckedThumbColor = colors.mutedInk,
                        uncheckedTrackColor = colors.canvas,
                        uncheckedBorderColor = colors.pillBorder
                    ),
                    modifier = Modifier.testTag("hub_journal_reminder_switch")
                )
            }

            if (journalReminderEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Reminder time",
                        style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                    )
                    OutlinedButton(
                        onClick = onOpenJournalTimePicker,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colors.pillBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("hub_journal_reminder_time")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = reminderTimeLabel,
                            color = colors.ink,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HubDefaultsAndSwipeSheet(
    state: HomeUiState,
    onSetDefaultPriority: (Priority) -> Unit,
    onSetSwipeLeftAction: (SwipeAction) -> Unit,
    onSetSwipeRightAction: (SwipeAction) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SixtyTheme.colors
    val swipeOptions = remember { SwipeAction.entries.filter { it != SwipeAction.NONE } }

    HubSheetContainer(
        title = "Defaults & swipe",
        subtitle = "Customize quick-add priority and drag gestures",
        testTag = "hub_sheet_defaults_swipe",
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Default priority",
                    style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Priority.entries.forEach { p ->
                        SelectablePill(
                            label = p.label,
                            selected = state.preferences.defaultPriority == p,
                            onClick = { onSetDefaultPriority(p) },
                            modifier = Modifier.testTag("hub_default_priority_${p.dbValue}")
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Swipe left",
                    style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swipeOptions.forEach { action ->
                        SelectablePill(
                            label = action.label,
                            selected = state.preferences.swipeLeftAction == action,
                            onClick = { onSetSwipeLeftAction(action) },
                            modifier = Modifier.testTag("swipe_left_${action.dbValue}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Swipe right",
                    style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swipeOptions.forEach { action ->
                        SelectablePill(
                            label = action.label,
                            selected = state.preferences.swipeRightAction == action,
                            onClick = { onSetSwipeRightAction(action) },
                            modifier = Modifier.testTag("swipe_right_${action.dbValue}")
                        )
                    }
                }
            }

            Text(
                text = "Applies to both categories and tasks. Complete applies to tasks; Manage opens quick options.",
                style = MaterialTheme.typography.bodySmall.copy(color = colors.subtleInk)
            )
        }
    }
}

@Composable
fun HubGoogleCalendarSheet(
    state: HomeUiState,
    onConnectGoogleCalendar: () -> Unit,
    onSyncGoogleCalendarNow: () -> Unit,
    onSetGoogleCalendarAutoSync: (Boolean) -> Unit,
    onRequestDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SixtyTheme.colors
    val isConnected = state.preferences.isGCalConnected
    val autoSyncEnabled = state.preferences.gcalSyncEnabled
    val statusLabel = when {
        state.gcalIsSyncing -> "Syncing…"
        state.gcalNeedsReauth -> "Reconnect"
        state.gcalPendingCount > 0 -> "${state.gcalPendingCount} pending"
        else -> "Synced"
    }
    val statusBg = when {
        state.gcalNeedsReauth -> colors.ragRedMuted
        state.gcalPendingCount > 0 || state.gcalIsSyncing -> colors.cobalt.copy(alpha = 0.12f)
        else -> colors.ragGreenMuted
    }
    val statusInk = when {
        state.gcalNeedsReauth -> colors.ragRedDot
        state.gcalPendingCount > 0 || state.gcalIsSyncing -> colors.cobalt
        else -> colors.ragGreenDot
    }

    HubSheetContainer(
        title = "Google Calendar",
        subtitle = if (isConnected) {
            state.preferences.gcalAccountEmail.orEmpty()
        } else {
            "Sync tasks out and view calendar events as Fixed blocks"
        },
        testTag = "hub_gcal_card",
        onDismiss = onDismiss
    ) {
        if (!isConnected) {
            Text(
                text = "Link your Google account to automatically populate tasks with due dates into your primary calendar. Completed tasks stay with a \"Done:\" prefix.",
                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
            )
            Button(
                onClick = onConnectGoogleCalendar,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cobalt,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_gcal_connect_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Connect Google Calendar",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusBg,
                        modifier = Modifier.testTag("hub_gcal_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (state.gcalIsSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp,
                                    color = statusInk
                                )
                            }
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = statusInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    state.preferences.gcalLastSyncedAt?.let { syncedAt ->
                        Text(
                            text = "Last synced: ${DateUtils.formatCompletedGroupDate(syncedAt)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.mutedInk)
                        )
                    }
                }

                state.gcalSyncError?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.ragRedDot)
                    )
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Auto-sync dated tasks",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "Keep tasks with due dates updated automatically",
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                        )
                    }
                    Switch(
                        checked = autoSyncEnabled,
                        onCheckedChange = onSetGoogleCalendarAutoSync,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.cobalt,
                            checkedBorderColor = colors.cobalt,
                            uncheckedThumbColor = colors.mutedInk,
                            uncheckedTrackColor = colors.canvas,
                            uncheckedBorderColor = colors.pillBorder
                        ),
                        modifier = Modifier.testTag("hub_gcal_autosync_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (state.gcalNeedsReauth) onConnectGoogleCalendar()
                            else onSyncGoogleCalendarNow()
                        },
                        enabled = !state.gcalIsSyncing,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.cobalt,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_gcal_sync_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.gcalNeedsReauth) "Reconnect" else "Sync now",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestDisconnect,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colors.pillBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_gcal_disconnect_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = null,
                            tint = colors.mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Disconnect",
                            color = colors.ink,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HubBackupSheet(
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SixtyTheme.colors
    HubSheetContainer(
        title = "Backup & Restore",
        subtitle = "Export or import all categories, tasks, sub-tasks, and journal entries as a portable JSON file.",
        testTag = "hub_sheet_backup",
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onExportJson,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cobalt,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hub_export_json_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export")
            }
            OutlinedButton(
                onClick = onImportJson,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colors.pillBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hub_import_json_button")
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import")
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
