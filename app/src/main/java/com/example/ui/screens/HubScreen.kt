package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CompletedBucket
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.ReminderOffset
import com.example.data.SwipeAction
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.ui.HomeUiState
import com.example.ui.components.PastelTaskRow
import com.example.ui.components.SixtyTimePickerDialog
import com.example.ui.theme.SixtyTheme

@Composable
fun HubScreen(
    state: HomeUiState,
    onSetDefaultPriority: (Priority) -> Unit,
    onSetDefaultReminderOffset: (Int?) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    notificationsGranted: Boolean,
    modifier: Modifier = Modifier,
    onSetSwipeLeftAction: (SwipeAction) -> Unit = {},
    onSetSwipeRightAction: (SwipeAction) -> Unit = {},
    onSetPushRemindersEnabled: (Boolean) -> Unit = {},
    onSetJournalEnabled: (Boolean) -> Unit = {},
    onSetJournalReminderEnabled: (Boolean) -> Unit = {},
    onSetJournalReminderTime: (String) -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onConnectGoogleCalendar: () -> Unit = {},
    onSyncGoogleCalendarNow: () -> Unit = {},
    onSetGoogleCalendarAutoSync: (Boolean) -> Unit = {},
    onDisconnectGoogleCalendar: () -> Unit = {}
) {
    HubMenuContent(
        state = state,
        notificationsGranted = notificationsGranted,
        onSetDefaultPriority = onSetDefaultPriority,
        onSetDefaultReminderOffset = onSetDefaultReminderOffset,
        onSetThemeMode = onSetThemeMode,
        onSetSwipeLeftAction = onSetSwipeLeftAction,
        onSetSwipeRightAction = onSetSwipeRightAction,
        onSetPushRemindersEnabled = onSetPushRemindersEnabled,
        onSetJournalEnabled = onSetJournalEnabled,
        onSetJournalReminderEnabled = onSetJournalReminderEnabled,
        onSetJournalReminderTime = onSetJournalReminderTime,
        onOpenJournal = onOpenJournal,
        onExportJson = onExportJson,
        onImportJson = onImportJson,
        onRequestNotificationPermission = onRequestNotificationPermission,
        onConnectGoogleCalendar = onConnectGoogleCalendar,
        onSyncGoogleCalendarNow = onSyncGoogleCalendarNow,
        onSetGoogleCalendarAutoSync = onSetGoogleCalendarAutoSync,
        onDisconnectGoogleCalendar = onDisconnectGoogleCalendar,
        modifier = modifier
    )
}

@Composable
private fun HubMenuContent(
    state: HomeUiState,
    notificationsGranted: Boolean,
    onSetDefaultPriority: (Priority) -> Unit,
    onSetDefaultReminderOffset: (Int?) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSwipeLeftAction: (SwipeAction) -> Unit,
    onSetSwipeRightAction: (SwipeAction) -> Unit,
    onSetPushRemindersEnabled: (Boolean) -> Unit,
    onSetJournalEnabled: (Boolean) -> Unit,
    onSetJournalReminderEnabled: (Boolean) -> Unit,
    onSetJournalReminderTime: (String) -> Unit,
    onOpenJournal: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onConnectGoogleCalendar: () -> Unit,
    onSyncGoogleCalendarNow: () -> Unit,
    onSetGoogleCalendarAutoSync: (Boolean) -> Unit,
    onDisconnectGoogleCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val swipeOptions = remember { SwipeAction.entries.filter { it != SwipeAction.NONE } }
    var showJournalTimePicker by remember { mutableStateOf(false) }
    var showDisconnectGCalDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 680.dp)
            .testTag("hub_screen_root"),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 18.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Hub",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Offline-first • Stored locally on this device",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                )
            }
        }

        // Appearance (Light / Dark / System) card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            SelectablePill(
                                label = mode.label,
                                selected = state.preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.dbValue}")
                            )
                        }
                    }
                }
            }
        }

        // Swipe Actions configuration card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Swipe,
                            contentDescription = null,
                            tint = colors.cobalt,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Swipe Actions",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            )
                            Text(
                                text = "Applies to both categories and tasks. Drag left or right to trigger an action.",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                            )
                        }
                    }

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
                        text = "Complete applies to tasks. Manage opens quick options for renaming, moving, priority, or deleting.",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.subtleInk)
                    )
                }
            }
        }

        // Quick-Add Defaults card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Quick-Add Defaults",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = colors.ink)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Default priority", style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk))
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Default reminder", style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk))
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

                    val remindersEnabled = state.preferences.pushRemindersEnabled
                    val journalEnabledForReminders = state.preferences.journalEnabled
                    val journalReminderEnabled = state.preferences.journalReminderEnabled
                    val reminderTimeLabel = remember(state.preferences.journalReminderTime) {
                        DateUtils.formatFriendlyTime(state.preferences.journalReminderTime)
                            .ifBlank { state.preferences.journalReminderTime }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        "Local Push Reminders",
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

                        if (journalEnabledForReminders) {
                            HorizontalDivider(
                                color = colors.divider,
                                modifier = Modifier.padding(start = 30.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 30.dp),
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
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.ink,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = when {
                                            !journalReminderEnabled -> "Off • In-app prompt only"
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 30.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Reminder time",
                                        style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                                    )
                                    OutlinedButton(
                                        onClick = { showJournalTimePicker = true },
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
            }
        }

        // Google Calendar Integration card
        item {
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
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.testTag("hub_gcal_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = if (isConnected) colors.cobalt else colors.mutedInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Google Calendar",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                )
                                Text(
                                    text = if (isConnected) {
                                        state.preferences.gcalAccountEmail.orEmpty()
                                    } else {
                                        "One-way sync to your primary calendar"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                                )
                            }
                        }
                        if (isConnected) {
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
                        }
                    }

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
                        val lastSyncedLabel = state.preferences.gcalLastSyncedAt?.let {
                            "Last synced: ${DateUtils.formatCompletedGroupDate(it)}"
                        }
                        if (lastSyncedLabel != null) {
                            Text(
                                text = lastSyncedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.mutedInk)
                            )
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
                                onClick = { showDisconnectGCalDialog = true },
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

        // Gratitude Journal card
        item {
            val journalEnabled = state.preferences.journalEnabled
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (journalEnabled) colors.cobalt else colors.mutedInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Gratitude Journal",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            )
                            Text(
                                text = if (journalEnabled) {
                                    "2 thankful things daily • Open from Home or Activity"
                                } else {
                                    "Off • Enable to start your daily journal"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                            )
                        }
                    }
                    Switch(
                        checked = journalEnabled,
                        onCheckedChange = onSetJournalEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.cobalt,
                            checkedBorderColor = colors.cobalt,
                            uncheckedThumbColor = colors.mutedInk,
                            uncheckedTrackColor = colors.canvas,
                            uncheckedBorderColor = colors.pillBorder
                        ),
                        modifier = Modifier.testTag("hub_journal_switch")
                    )
                }
            }
        }

        // Manual JSON Backup / Restore
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Backup & Restore",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = colors.ink)
                    )
                    Text(
                        text = "Export or import all categories, tasks, sub-tasks, and journal entries as a portable JSON file.",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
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
                }
            }
        }
    }

    if (showJournalTimePicker) {
        SixtyTimePickerDialog(
            initialTimeKey = state.preferences.journalReminderTime,
            onDismiss = { showJournalTimePicker = false },
            onConfirm = { newTime ->
                onSetJournalReminderTime(newTime)
                showJournalTimePicker = false
            }
        )
    }

    if (showDisconnectGCalDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectGCalDialog = false },
            containerColor = colors.card,
            title = {
                Text(
                    text = "Disconnect Google Calendar?",
                    color = colors.ink,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Sydue will stop syncing tasks and revoke access to your Google account. Events already on your Google Calendar will stay there.",
                    color = colors.mutedInk,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectGCalDialog = false
                        onDisconnectGoogleCalendar()
                    },
                    modifier = Modifier.testTag("hub_gcal_disconnect_confirm_button")
                ) {
                    Text("Disconnect", color = colors.ragRedDot, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectGCalDialog = false }) {
                    Text("Cancel", color = colors.ink)
                }
            }
        )
    }
}

@Composable
fun CompletedTasksScreen(
    state: HomeUiState,
    onBack: () -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
    onClearOlder: () -> Unit = {},
    showBackButton: Boolean = true
) {
    BackHandler(enabled = showBackButton, onBack = onBack)
    val colors = SixtyTheme.colors
    var showClearConfirm by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredCompleted = remember(state.completedTasks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.completedTasks else {
            state.completedTasks.filter { tws ->
                tws.task.title.lowercase().contains(q) ||
                    (tws.task.description?.lowercase()?.contains(q) == true)
            }
        }
    }

    val groupedBuckets = remember(filteredCompleted) {
        filteredCompleted
            .groupBy { DateUtils.completedBucketFor(it.task.completedAt) }
            .entries
            .sortedBy { it.key.order }
    }

    val hasOlderThanWeek = remember(state.completedTasks) {
        state.completedTasks.any { DateUtils.completedBucketFor(it.task.completedAt) == CompletedBucket.EARLIER }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 680.dp)
            .testTag("completed_screen_root")
    ) {
        if (showBackButton) {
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
                    border = BorderStroke(1.dp, colors.pillBorder)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("completed_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.ink)
                    }
                }
                Text("Completed", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = colors.ink))
                if (state.completedTasks.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag("completed_clear_all_button")
                    ) {
                        Text("Clear all", color = colors.ragRedDot, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Completed",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (state.completedTasks.isEmpty()) {
                            "Finished tasks rest here"
                        } else {
                            "${state.completedTasks.size} finished"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                    )
                }
                if (state.completedTasks.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag("completed_clear_all_button")
                    ) {
                        Text("Clear all", color = colors.ragRedDot, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (state.completedTasks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.pillBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search completed…",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.subtleInk)
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                                cursorBrush = SolidColor(colors.cobalt),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("completed_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("completed_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
                if (hasOlderThanWeek) {
                    OutlinedButton(
                        onClick = onClearOlder,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, colors.pillBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("completed_clear_older_button")
                    ) {
                        Text(
                            text = "Clear older",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.mutedInk)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        if (state.completedTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = colors.subtleInk, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No completed tasks yet", style = MaterialTheme.typography.titleMedium.copy(color = colors.ink))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Check off a task and it will rest here.", style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk), textAlign = TextAlign.Center)
                }
            }
        } else if (groupedBuckets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.subtleInk, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No matching completed tasks", style = MaterialTheme.typography.titleMedium.copy(color = colors.ink))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groupedBuckets.forEach { (bucket, itemsInBucket) ->
                    item(key = "bucket_${bucket.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = colors.ink,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "${itemsInBucket.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.mutedInk,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                    items(items = itemsInBucket, key = { "done_${it.task.id}" }) { item ->
                        val task = item.task
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                PastelTaskRow(
                                    task = task,
                                    subTasks = item.subTasks,
                                    showPriorityBadge = true,
                                    mutedStyle = true,
                                    showDateSubtitle = bucket != CompletedBucket.TODAY,
                                    onCheckToggle = { onRestoreTask(task) },
                                    onClick = { onRestoreTask(task) }
                                )
                            }
                            IconButton(onClick = { onRestoreTask(task) }) {
                                Icon(Icons.Rounded.Restore, contentDescription = "Restore ${task.title}", tint = colors.cobalt, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDeleteTask(task) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${task.title}", tint = colors.mutedInk, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.card,
            titleContentColor = colors.ink,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Clear all completed?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("All ${state.completedTasks.size} completed tasks will be permanently deleted.", color = colors.mutedInk) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.ragRedDot, contentColor = Color.White)
                ) { Text("Clear all") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel", color = colors.mutedInk) }
            }
        )
    }
}
