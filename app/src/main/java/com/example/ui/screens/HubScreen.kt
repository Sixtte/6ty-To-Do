package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CompletedBucket
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.SwipeAction
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.ui.HomeUiState
import com.example.ui.components.HubAppearanceSheet
import com.example.ui.components.HubBackupSheet
import com.example.ui.components.HubDefaultsAndSwipeSheet
import com.example.ui.components.HubGoogleCalendarSheet
import com.example.ui.components.HubRemindersSheet
import com.example.ui.components.HubSettingsSheet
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
    onOpenActivity: () -> Unit = {},
    onOpenCompleted: () -> Unit = {},
    onSetSwipeLeftAction: (SwipeAction) -> Unit = {},
    onSetSwipeRightAction: (SwipeAction) -> Unit = {},
    onSetPushRemindersEnabled: (Boolean) -> Unit = {},
    onSetJournalReminderEnabled: (Boolean) -> Unit = {},
    onSetJournalReminderTime: (String) -> Unit = {},
    onConnectGoogleCalendar: () -> Unit = {},
    onSyncGoogleCalendarNow: () -> Unit = {},
    onSetGoogleCalendarAutoSync: (Boolean) -> Unit = {},
    onDisconnectGoogleCalendar: () -> Unit = {}
) {
    val colors = SixtyTheme.colors
    var activeSheet by remember { mutableStateOf<HubSettingsSheet?>(null) }
    var showJournalTimePicker by remember { mutableStateOf(false) }
    var showDisconnectGCalDialog by remember { mutableStateOf(false) }

    val reminderTimeLabel = remember(state.preferences.journalReminderTime) {
        DateUtils.formatFriendlyTime(state.preferences.journalReminderTime)
            .ifBlank { state.preferences.journalReminderTime }
    }
    val remindersSubtitle = when {
        state.preferences.pushRemindersEnabled && state.preferences.journalReminderEnabled ->
            "On · $reminderTimeLabel journal"
        state.preferences.pushRemindersEnabled -> "Task alerts on"
        state.preferences.journalReminderEnabled -> "Daily journal at $reminderTimeLabel"
        else -> "Off"
    }
    val calendarSubtitle = when {
        !state.preferences.isGCalConnected -> "Not connected"
        state.gcalIsSyncing -> "Syncing…"
        state.gcalNeedsReauth -> "Reconnect needed"
        state.gcalPendingCount > 0 -> "${state.gcalPendingCount} pending"
        else -> state.preferences.gcalAccountEmail ?: "Connected"
    }
    val calendarAccent = when {
        state.gcalNeedsReauth -> colors.ragRedDot
        state.preferences.isGCalConnected -> colors.ragGreenDot
        else -> colors.mutedInk
    }

    val completedCount = state.completedTasks.size
    val completedSubtitle = when (completedCount) {
        0 -> "None finished yet"
        1 -> "1 finished task"
        else -> "$completedCount finished tasks"
    }
    val activitySubtitle = if (state.currentStreakDays > 0) {
        "${state.currentStreakDays}d streak · Lv ${state.streakLevel}"
    } else {
        "Weekly pace & momentum"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .testTag("hub_screen_root")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 144.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Hub",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Insights, preferences & connected apps",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                    )
                }
            }

            // Insights group
            item {
                HubMenuGroup(title = "Insights") {
                    HubMenuRow(
                        icon = Icons.Rounded.Insights,
                        iconTint = colors.cobalt,
                        title = "Activity",
                        subtitle = activitySubtitle,
                        testTag = "hub_row_activity",
                        onClick = onOpenActivity
                    )
                    HubRowDivider()
                    HubMenuRow(
                        icon = Icons.Rounded.CheckCircleOutline,
                        iconTint = colors.teal,
                        title = "Completed Tasks",
                        subtitle = completedSubtitle,
                        testTag = "hub_row_completed",
                        onClick = onOpenCompleted
                    )
                }
            }

            // Preferences group
            item {
                HubMenuGroup(title = "Preferences") {
                    HubMenuRow(
                        icon = Icons.Rounded.DarkMode,
                        iconTint = colors.cobalt,
                        title = "Appearance",
                        subtitle = state.preferences.themeMode.label,
                        testTag = "hub_row_appearance",
                        onClick = { activeSheet = HubSettingsSheet.APPEARANCE }
                    )
                    HubRowDivider()
                    HubMenuRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = colors.cobalt,
                        title = "Reminders",
                        subtitle = remindersSubtitle,
                        testTag = "hub_row_reminders",
                        onClick = { activeSheet = HubSettingsSheet.REMINDERS }
                    )
                    HubRowDivider()
                    HubMenuRow(
                        icon = Icons.Rounded.Tune,
                        iconTint = colors.mutedInk,
                        title = "Defaults & Swipe",
                        subtitle = "${state.preferences.defaultPriority.label} · ${state.preferences.swipeLeftAction.label} / ${state.preferences.swipeRightAction.label}",
                        testTag = "hub_row_defaults_swipe",
                        onClick = { activeSheet = HubSettingsSheet.DEFAULTS_SWIPE }
                    )
                }
            }

            // Connected & Data group
            item {
                HubMenuGroup(title = "Connected & Data") {
                    HubMenuRow(
                        icon = Icons.Rounded.EventAvailable,
                        iconTint = calendarAccent,
                        title = "Google Calendar",
                        subtitle = calendarSubtitle,
                        testTag = "hub_row_gcal",
                        onClick = { activeSheet = HubSettingsSheet.GOOGLE_CALENDAR }
                    )
                    HubRowDivider()
                    HubMenuRow(
                        icon = Icons.Rounded.CloudUpload,
                        iconTint = colors.mutedInk,
                        title = "Backup & Restore",
                        subtitle = "Export or import JSON",
                        testTag = "hub_row_backup",
                        onClick = { activeSheet = HubSettingsSheet.BACKUP }
                    )
                }
            }

            item {
                Text(
                    text = "Offline-first • Stored locally on this device",
                    style = MaterialTheme.typography.labelSmall.copy(color = colors.subtleInk),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }

    when (activeSheet) {
        HubSettingsSheet.APPEARANCE -> HubAppearanceSheet(
            currentMode = state.preferences.themeMode,
            onSelectMode = onSetThemeMode,
            onDismiss = { activeSheet = null }
        )

        HubSettingsSheet.REMINDERS -> HubRemindersSheet(
            state = state,
            notificationsGranted = notificationsGranted,
            onSetDefaultReminderOffset = onSetDefaultReminderOffset,
            onSetPushRemindersEnabled = onSetPushRemindersEnabled,
            onSetJournalReminderEnabled = onSetJournalReminderEnabled,
            onOpenJournalTimePicker = { showJournalTimePicker = true },
            onRequestNotificationPermission = onRequestNotificationPermission,
            onDismiss = { activeSheet = null }
        )

        HubSettingsSheet.DEFAULTS_SWIPE -> HubDefaultsAndSwipeSheet(
            state = state,
            onSetDefaultPriority = onSetDefaultPriority,
            onSetSwipeLeftAction = onSetSwipeLeftAction,
            onSetSwipeRightAction = onSetSwipeRightAction,
            onDismiss = { activeSheet = null }
        )

        HubSettingsSheet.GOOGLE_CALENDAR -> HubGoogleCalendarSheet(
            state = state,
            onConnectGoogleCalendar = onConnectGoogleCalendar,
            onSyncGoogleCalendarNow = onSyncGoogleCalendarNow,
            onSetGoogleCalendarAutoSync = onSetGoogleCalendarAutoSync,
            onRequestDisconnect = { showDisconnectGCalDialog = true },
            onDismiss = { activeSheet = null }
        )

        HubSettingsSheet.BACKUP -> HubBackupSheet(
            onExportJson = onExportJson,
            onImportJson = onImportJson,
            onDismiss = { activeSheet = null }
        )

        null -> Unit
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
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
                        activeSheet = null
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
private fun HubMenuGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = SixtyTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                color = colors.mutedInk,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.pillBorder),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun HubMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = SixtyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.ink,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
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

@Composable
private fun HubRowDivider() {
    HorizontalDivider(
        color = SixtyTheme.colors.divider,
        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
    )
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
                Text("Completed", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, color = colors.ink))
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
                            fontWeight = FontWeight.SemiBold,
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
                                    fontWeight = FontWeight.SemiBold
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
