package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Swipe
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.data.ReminderOffset
import com.example.data.SwipeAction
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.ui.HomeUiState
import com.example.ui.components.PastelTaskRow
import com.example.ui.components.SwipeActionContainer
import com.example.ui.components.swipeActionSpec
import com.example.ui.theme.SixtyTheme

enum class HubSubView {
    MENU,
    COMPLETED,
    MANAGE_CATEGORIES
}

@Composable
fun HubScreen(
    state: HomeUiState,
    onBackToHome: () -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onDeleteCompletedTask: (TaskEntity) -> Unit,
    onClearAllCompleted: () -> Unit,
    onCreateCategory: (String) -> Unit,
    onRenameCategory: (CategoryEntity, String) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onMoveCategoryUpDown: (List<CategoryEntity>, String, Int) -> Unit,
    onDeleteCategoryMoveTasks: (String, String?) -> Unit,
    onDeleteCategoryWithTasks: (String) -> Unit,
    onSetDefaultPriority: (Priority) -> Unit,
    onSetDefaultReminderOffset: (Int?) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSwipeLeftAction: (SwipeAction) -> Unit = {},
    onSetSwipeRightAction: (SwipeAction) -> Unit = {},
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    notificationsGranted: Boolean,
    onOpenCompletedTab: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var subView by remember { mutableStateOf(HubSubView.MENU) }

    when (subView) {
        HubSubView.MENU -> HubMenuContent(
            state = state,
            notificationsGranted = notificationsGranted,
            onOpenCompleted = {
                if (onOpenCompletedTab != null) {
                    onOpenCompletedTab()
                } else {
                    subView = HubSubView.COMPLETED
                }
            },
            onOpenManageCategories = { subView = HubSubView.MANAGE_CATEGORIES },
            onSetDefaultPriority = onSetDefaultPriority,
            onSetDefaultReminderOffset = onSetDefaultReminderOffset,
            onSetThemeMode = onSetThemeMode,
            onSetSwipeLeftAction = onSetSwipeLeftAction,
            onSetSwipeRightAction = onSetSwipeRightAction,
            onExportJson = onExportJson,
            onImportJson = onImportJson,
            onRequestNotificationPermission = onRequestNotificationPermission,
            modifier = modifier
        )

        HubSubView.COMPLETED -> CompletedTasksScreen(
            state = state,
            onBack = { subView = HubSubView.MENU },
            onRestoreTask = onRestoreTask,
            onDeleteTask = onDeleteCompletedTask,
            onClearAll = onClearAllCompleted,
            modifier = modifier
        )

        HubSubView.MANAGE_CATEGORIES -> ManageCategoriesScreen(
            categories = state.categories,
            taskCountByCategory = remember(state.activeTasks) {
                state.activeTasks.groupBy { it.task.categoryId }.mapValues { it.value.size }
            },
            swipeLeftAction = state.preferences.swipeLeftAction,
            swipeRightAction = state.preferences.swipeRightAction,
            onBack = { subView = HubSubView.MENU },
            onCreateCategory = onCreateCategory,
            onRenameCategory = onRenameCategory,
            onReorderCategories = onReorderCategories,
            onMoveCategoryUpDown = onMoveCategoryUpDown,
            onDeleteCategoryMoveTasks = onDeleteCategoryMoveTasks,
            onDeleteCategoryWithTasks = onDeleteCategoryWithTasks,
            modifier = modifier
        )
    }
}

@Composable
private fun HubMenuContent(
    state: HomeUiState,
    notificationsGranted: Boolean,
    onOpenCompleted: () -> Unit,
    onOpenManageCategories: () -> Unit,
    onSetDefaultPriority: (Priority) -> Unit,
    onSetDefaultReminderOffset: (Int?) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSwipeLeftAction: (SwipeAction) -> Unit,
    onSetSwipeRightAction: (SwipeAction) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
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

        // Quick navigation cards: Completed & Manage Categories
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.pillBorder),
                shadowElevation = 2.dp
            ) {
                Column {
                    HubActionRow(
                        icon = Icons.Rounded.CheckCircleOutline,
                        iconTint = colors.teal,
                        title = "Completed Tasks",
                        subtitle = if (state.completedTasks.isEmpty()) "None yet" else "${state.completedTasks.size} finished",
                        testTag = "hub_completed_row",
                        onClick = onOpenCompleted
                    )
                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    HubActionRow(
                        icon = Icons.Rounded.FolderOpen,
                        iconTint = colors.cobalt,
                        title = "Manage Categories",
                        subtitle = if (state.categories.isEmpty()) "No categories yet" else "${state.categories.size} categories",
                        testTag = "hub_categories_row",
                        onClick = onOpenManageCategories
                    )
                }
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
                            SwipeAction.entries.forEach { action ->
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
                            SwipeAction.entries.forEach { action ->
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Priority.entries.forEach { p ->
                                SelectablePill(
                                    label = p.label,
                                    selected = state.preferences.defaultPriority == p,
                                    onClick = { onSetDefaultPriority(p) },
                                    modifier = Modifier.weight(1f)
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (notificationsGranted) colors.teal else colors.mutedInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Local Push Reminders", style = MaterialTheme.typography.bodyLarge.copy(color = colors.ink))
                                Text(
                                    text = if (notificationsGranted) "Allowed" else "Tap to enable notifications",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                                )
                            }
                        }
                        if (!notificationsGranted) {
                            TextButton(onClick = onRequestNotificationPermission) {
                                Text("Allow", color = colors.cobalt, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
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
                        text = "Export or import all categories, tasks, and sub-tasks as a portable JSON file.",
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
}

@Composable
private fun HubActionRow(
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
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, color = colors.ink))
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.subtleInk)
    }
}

@Composable
fun CompletedTasksScreen(
    state: HomeUiState,
    onBack: () -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onClearAll: () -> Unit,
    showBackButton: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = showBackButton, onBack = onBack)
    val colors = SixtyTheme.colors
    var showClearConfirm by remember { mutableStateOf(false) }

    val grouped = remember(state.completedTasks) {
        state.completedTasks
            .map { it.task }
            .groupBy { DateUtils.completedSortDayKey(it.completedAt) }
            .entries
            .sortedByDescending { it.key }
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
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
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
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                grouped.forEach { (dayKey, tasks) ->
                    item(key = "grp_$dayKey") {
                        Text(
                            text = DateUtils.formatCompletedGroupDate(tasks.firstOrNull()?.completedAt),
                            style = MaterialTheme.typography.titleSmall.copy(color = colors.mutedInk),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(items = tasks, key = { "done_${it.id}" }) { task ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                PastelTaskRow(
                                    task = task,
                                    mutedStyle = true,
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

@Composable
private fun ManageCategoriesScreen(
    categories: List<CategoryEntity>,
    taskCountByCategory: Map<String?, Int>,
    swipeLeftAction: SwipeAction,
    swipeRightAction: SwipeAction,
    onBack: () -> Unit,
    onCreateCategory: (String) -> Unit,
    onRenameCategory: (CategoryEntity, String) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onMoveCategoryUpDown: (List<CategoryEntity>, String, Int) -> Unit,
    onDeleteCategoryMoveTasks: (String, String?) -> Unit,
    onDeleteCategoryWithTasks: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = SixtyTheme.colors
    val haptics = LocalHapticFeedback.current

    var showAddDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<CategoryEntity?>(null) }

    var draggingCatId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragFingerY by remember { mutableFloatStateOf(0f) }
    var listTopInRoot by remember { mutableFloatStateOf(0f) }
    val rowBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 680.dp)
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
                border = BorderStroke(1.dp, colors.pillBorder)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("manage_cat_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
            }
            Text("Manage Categories", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = colors.ink))
            Surface(shape = CircleShape, color = colors.cobalt) {
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("manage_cat_add_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add category", tint = Color.White)
                }
            }
        }

        if (categories.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.subtleInk, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No categories yet", style = MaterialTheme.typography.titleMedium.copy(color = colors.ink))
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White)
                    ) { Text("Create first category") }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { listTopInRoot = it.positionInRoot().y },
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(items = categories, key = { _, cat -> cat.id }) { idx, cat ->
                    val isDragging = draggingCatId == cat.id
                    val count = taskCountByCategory[cat.id] ?: 0
                    val handleSwipe: (SwipeAction) -> (() -> Unit)? = { action ->
                        when (action) {
                            SwipeAction.NONE, SwipeAction.COMPLETE, SwipeAction.MANAGE, SwipeAction.MOVE -> null
                            SwipeAction.DELETE -> { { deleteTarget = cat } }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                if (isDragging) {
                                    translationY = dragOffsetY
                                    scaleX = 1.02f
                                    scaleY = 1.02f
                                }
                            }
                            .onGloballyPositioned { coords ->
                                val top = coords.positionInRoot().y - listTopInRoot
                                rowBounds[cat.id] = top to (top + coords.size.height)
                            }
                            .pointerInput(cat.id, categories) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { start ->
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggingCatId = cat.id
                                        dragOffsetY = 0f
                                        dragFingerY = (rowBounds[cat.id]?.first ?: 0f) + start.y
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffsetY += amount.y
                                        dragFingerY += amount.y
                                    },
                                    onDragEnd = {
                                        val fromIdx = categories.indexOfFirst { it.id == draggingCatId }
                                        if (fromIdx >= 0) {
                                            val target = categories
                                                .mapIndexedNotNull { i, c ->
                                                    val b = rowBounds[c.id] ?: return@mapIndexedNotNull null
                                                    i to kotlin.math.abs(dragFingerY - (b.first + b.second) / 2f)
                                                }
                                                .minByOrNull { it.second }?.first ?: fromIdx
                                            if (target != fromIdx) {
                                                val mutable = categories.toMutableList()
                                                val moved = mutable.removeAt(fromIdx)
                                                mutable.add(target, moved)
                                                onReorderCategories(mutable)
                                            }
                                        }
                                        draggingCatId = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingCatId = null
                                        dragOffsetY = 0f
                                    }
                                )
                            }
                    ) {
                        SwipeActionContainer(
                            shape = RoundedCornerShape(18.dp),
                            enabled = draggingCatId == null,
                            leftSwipeSpec = handleSwipe(swipeLeftAction)?.let { swipeActionSpec(swipeLeftAction, colors, forCategory = true) },
                            onSwipeLeft = handleSwipe(swipeLeftAction),
                            rightSwipeSpec = handleSwipe(swipeRightAction)?.let { swipeActionSpec(swipeRightAction, colors, forCategory = true) },
                            onSwipeRight = handleSwipe(swipeRightAction)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.card,
                                border = BorderStroke(1.dp, if (isDragging) colors.cobalt else colors.pillBorder),
                                shadowElevation = if (isDragging) 10.dp else 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.DragIndicator, contentDescription = "Drag to reorder", tint = colors.subtleInk, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, color = colors.ink))
                                        Text("$count active tasks", style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk))
                                    }
                                    if (idx > 0) {
                                        IconButton(onClick = { onMoveCategoryUpDown(categories, cat.id, -1) }) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.mutedInk, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < categories.lastIndex) {
                                        IconButton(onClick = { onMoveCategoryUpDown(categories, cat.id, 1) }) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.mutedInk, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { renameTarget = cat }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename ${cat.name}", tint = colors.cobalt, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deleteTarget = cat }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${cat.name}", tint = colors.ragRedDot, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CreateCategoryDialog(
            onDismiss = { showAddDialog = false },
            onCreate = { name ->
                onCreateCategory(name)
                showAddDialog = false
            }
        )
    }

    renameTarget?.let { cat ->
        CreateCategoryDialog(
            initialName = cat.name,
            title = "Rename category",
            confirmLabel = "Save",
            onDismiss = { renameTarget = null },
            onCreate = { name ->
                onRenameCategory(cat, name)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { cat ->
        val taskCount = taskCountByCategory[cat.id] ?: 0
        val fallbackCat = categories.firstOrNull { it.id != cat.id }
        DeleteCategoryDialog(
            category = cat,
            taskCount = taskCount,
            fallbackCategoryName = fallbackCat?.name,
            onDismiss = { deleteTarget = null },
            onMoveTasksAndDelete = {
                onDeleteCategoryMoveTasks(cat.id, fallbackCat?.id)
                deleteTarget = null
            },
            onDeleteWithTasks = {
                onDeleteCategoryWithTasks(cat.id)
                deleteTarget = null
            }
        )
    }
}
