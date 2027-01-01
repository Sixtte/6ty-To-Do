package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calendar.GCalAuthOutcome
import com.example.data.DateUtils
import com.example.data.ThemeMode
import com.example.reminders.ReminderScheduler
import com.example.scheduling.ScheduleConfig
import com.example.ui.SixtyViewModel
import com.example.ui.components.DockDestination
import com.example.ui.components.FloatingUndoToast
import com.example.ui.components.FrostedDock
import com.example.ui.components.PlanPreviewDialog
import com.example.ui.components.SixtySplashOverlay
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CompletedTasksScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.QuickAddSheet
import com.example.ui.screens.TaskDetailScreen
import com.example.ui.screens.UpcomingRemindersSheet
import com.example.ui.screens.WeeklyActivityScreen
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var deepLinkTaskId by mutableStateOf<String?>(null)
    private var deepLinkQuickAdd by mutableStateOf(false)
    private var deepLinkOpenJournal by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        deepLinkTaskId = intent?.getStringExtra(ReminderScheduler.EXTRA_TASK_ID)
        deepLinkQuickAdd = intent?.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_QUICK_ADD, false) == true
        deepLinkOpenJournal = intent?.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_JOURNAL, false) == true

        setContent {
            val viewModel: SixtyViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (state.preferences.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            val view = LocalView.current
            if (!view.isInEditMode) {
                val lightSystemIcons = !useDarkTheme
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = lightSystemIcons
                        isAppearanceLightNavigationBars = lightSystemIcons
                    }
                }
            }

            SixtyTheme(darkTheme = useDarkTheme) {
                SixtyRootApp(
                    viewModel = viewModel,
                    useDarkTheme = useDarkTheme,
                    pendingDeepLinkTaskId = deepLinkTaskId,
                    pendingOpenQuickAdd = deepLinkQuickAdd,
                    pendingOpenJournal = deepLinkOpenJournal,
                    onConsumeDeepLink = { deepLinkTaskId = null },
                    onConsumeQuickAdd = { deepLinkQuickAdd = false },
                    onConsumeOpenJournal = { deepLinkOpenJournal = false },
                    onJournalVisibleChange = {}
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkTaskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID)
        if (intent.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_QUICK_ADD, false)) {
            deepLinkQuickAdd = true
        }
        if (intent.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_JOURNAL, false)) {
            deepLinkOpenJournal = true
        }
    }
}

@Composable
private fun SixtyRootApp(
    viewModel: SixtyViewModel,
    useDarkTheme: Boolean,
    pendingDeepLinkTaskId: String?,
    pendingOpenQuickAdd: Boolean,
    pendingOpenJournal: Boolean,
    onConsumeDeepLink: () -> Unit,
    onConsumeQuickAdd: () -> Unit,
    onConsumeOpenJournal: () -> Unit,
    onJournalVisibleChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val planProposal by viewModel.planProposal.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val reduceMotion = remember { isReduceMotionEnabled(context) }

    var showSplash by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(DockDestination.HOME) }
    var hubSubPage by remember { mutableStateOf<String>("NONE") }
    var selectedCalendarDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var activeDetailTaskId by remember { mutableStateOf<String?>(null) }

    var showQuickAdd by remember { mutableStateOf(false) }
    var quickAddCategoryId by remember { mutableStateOf<String?>(null) }
    var quickAddDateKey by remember { mutableStateOf<String?>(null) }
    var quickAddTimeKey by remember { mutableStateOf<String?>(null) }
    var quickAddDurationMinutes by remember { mutableStateOf(ScheduleConfig.DEFAULT_DURATION_MINUTES) }
    var quickAddPriority by remember { mutableStateOf<com.example.data.Priority?>(null) }
    var showRemindersSheet by remember { mutableStateOf(false) }
    var waitingForNotifResult by remember { mutableStateOf(false) }

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        waitingForNotifResult = false
        if (granted) {
            viewModel.setPushRemindersEnabled(true)
        }
    }

    val requestNotificationsIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    Toast.makeText(context, "Backup exported", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Empty file")
                }.onSuccess { json ->
                    viewModel.importBackupJson(json)
                }.onFailure {
                    Toast.makeText(context, "Could not open backup file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var pendingGCalAuthMode by remember { mutableStateOf<String?>(null) }

    val gcalAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val mode = pendingGCalAuthMode
        pendingGCalAuthMode = null
        if (result.resultCode == Activity.RESULT_OK) {
            val token = viewModel.getGCalAuthManager().extractTokenFromIntent(result.data)
            if (token != null) {
                if (mode == "sync") {
                    viewModel.syncGoogleCalendarWithToken(token)
                } else {
                    viewModel.onGCalAuthorizedForConnect(token)
                }
            } else {
                viewModel.showGCalMessage("Could not retrieve Google Calendar authorization")
            }
        } else {
            viewModel.showGCalMessage("Google Calendar connection cancelled")
        }
    }

    val launchGCalAuth: (String) -> Unit = { mode ->
        scope.launch {
            when (val outcome = viewModel.getGCalAuthManager().authorize(context)) {
                is GCalAuthOutcome.Authorized -> {
                    if (mode == "sync") {
                        viewModel.syncGoogleCalendarWithToken(outcome.accessToken)
                    } else {
                        viewModel.onGCalAuthorizedForConnect(outcome.accessToken)
                    }
                }
                is GCalAuthOutcome.NeedsResolution -> {
                    pendingGCalAuthMode = mode
                    gcalAuthLauncher.launch(
                        IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                    )
                }
                is GCalAuthOutcome.Failed -> {
                    viewModel.showGCalMessage(outcome.message)
                }
            }
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    LaunchedEffect(state.isLoaded, state.preferences.isGCalConnected, state.preferences.gcalSyncEnabled) {
        if (state.isLoaded && state.preferences.isGCalConnected && state.preferences.gcalSyncEnabled) {
            viewModel.triggerQuietGCalSyncOnStart()
        }
    }

    LaunchedEffect(pendingDeepLinkTaskId) {
        if (!pendingDeepLinkTaskId.isNullOrBlank()) {
            activeDetailTaskId = pendingDeepLinkTaskId
            showSplash = false
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(pendingOpenQuickAdd) {
        if (pendingOpenQuickAdd) {
            quickAddCategoryId = null
            quickAddDateKey = DateUtils.todayKey()
            quickAddTimeKey = null
            quickAddDurationMinutes = ScheduleConfig.DEFAULT_DURATION_MINUTES
            quickAddPriority = null
            showQuickAdd = true
            showSplash = false
            onConsumeQuickAdd()
        }
    }

    LaunchedEffect(activeTab, activeDetailTaskId) {
        onJournalVisibleChange(activeTab == DockDestination.JOURNAL && activeDetailTaskId == null)
    }

    LaunchedEffect(pendingOpenJournal) {
        if (pendingOpenJournal) {
            activeTab = DockDestination.JOURNAL
            hubSubPage = "NONE"
            showSplash = false
            onConsumeOpenJournal()
        }
    }

    LaunchedEffect(showSplash, state.isLoaded, state.preferences.notificationPromptShown) {
        if (!showSplash && state.isLoaded && !state.preferences.notificationPromptShown) {
            viewModel.setNotificationPromptShown(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                waitingForNotifResult = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    BackHandler(enabled = activeDetailTaskId == null && activeTab != DockDestination.HOME) {
        if (activeTab == DockDestination.HUB && hubSubPage != "NONE") {
            hubSubPage = if (hubSubPage == "COMPLETED_FROM_ACTIVITY") "ACTIVITY" else "NONE"
        } else {
            activeTab = DockDestination.HOME
        }
    }

    val detailTaskFlow = remember(activeDetailTaskId) {
        activeDetailTaskId?.let { viewModel.observeTask(it) }
    }
    val detailTaskSnapshot = detailTaskFlow?.collectAsStateWithLifecycle(initialValue = null)?.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SixtyTheme.colors.canvas)
    ) {
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                } else {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                        if (forward) it / 4 else -it / 4
                    } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) {
                            if (forward) -it / 5 else it / 5
                        } + fadeOut(tween(180)))
                }
            },
            label = "mainTabs"
        ) { tab ->
            when (tab) {
                DockDestination.HOME -> HomeScreen(
                    state = state,
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterChange = viewModel::setActiveFilter,
                    onTaskClick = { taskId -> activeDetailTaskId = taskId },
                    onTaskCompleteToggle = viewModel::triggerCompleteTask,
                    onCreateCategory = { name -> viewModel.createCategory(name) },
                    onOpenQuickAdd = { catId ->
                        quickAddCategoryId = catId
                        quickAddDateKey = null
                        quickAddTimeKey = null
                        quickAddDurationMinutes = ScheduleConfig.DEFAULT_DURATION_MINUTES
                        quickAddPriority = null
                        showQuickAdd = true
                    },
                    onOpenQuickAddWithDefaults = { catId, priority, dueDateKey ->
                        quickAddCategoryId = catId
                        quickAddPriority = priority
                        quickAddDateKey = dueDateKey
                        quickAddTimeKey = null
                        quickAddDurationMinutes = ScheduleConfig.DEFAULT_DURATION_MINUTES
                        showQuickAdd = true
                    },
                    onOpenReminders = { showRemindersSheet = true },
                    onToggleDarkMode = {
                        viewModel.setThemeMode(if (useDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
                    },
                    onCommitTaskOrder = viewModel::commitTaskOrder,
                    onMoveTaskToCategory = viewModel::moveTaskToCategory,
                    onMoveTaskUpDown = viewModel::moveTaskUpDown,
                    onReorderCategories = viewModel::reorderCategories,
                    onMoveCategoryUpDown = viewModel::moveCategoryUpDown,
                    onRenameCategory = viewModel::renameCategory,
                    onCreateCategoryWithStyle = { name, colorHex, iconName ->
                        viewModel.createCategory(name, colorHex, iconName)
                    },
                    onUpdateCategoryStyle = viewModel::updateCategoryStyle,
                    onDeleteCategoryMoveTasks = viewModel::deleteCategoryMoveTasks,
                    onDeleteCategoryWithTasks = viewModel::deleteCategoryWithTasks,
                    onDeleteTask = viewModel::triggerDeleteTask,
                    onCycleTaskPriority = viewModel::cycleTaskPriority,
                    onUpdateTaskPriority = viewModel::updateTaskPriority,
                    onUpdateTaskDueDate = viewModel::updateTaskDueDate,
                    onSetTaskViewLayout = viewModel::setTaskViewLayout,
                    onSetTaskGrouping = viewModel::setTaskGrouping,
                    onSetTaskSortOrder = viewModel::setTaskSortOrder,
                    onSetTaskDueFilter = viewModel::setTaskDueFilter,
                    onResetDisplaySettings = viewModel::resetDisplaySettings,
                    onQuickAddInline = { title, dueDate, dueTime, durationMins, dismissed ->
                        viewModel.createTask(
                            title = title,
                            categoryId = null,
                            priority = state.preferences.defaultPriority,
                            description = null,
                            dueDate = dueDate,
                            dueTime = dueTime,
                            reminderOffsetMins = if (dueTime != null) state.preferences.defaultReminderOffsetMins else null,
                            subTaskTitles = emptyList(),
                            durationMinutes = durationMins,
                            parsedTimeDismissed = dismissed
                        )
                    },
                    onUpdateTaskDuration = viewModel::updateTaskDuration,
                    onPlanItClick = { task -> viewModel.proposePlanForTask(task) },
                    onOpenJournal = { activeTab = DockDestination.JOURNAL }
                )

                DockDestination.CALENDAR -> CalendarScreen(
                    state = state,
                    selectedDateKey = selectedCalendarDate,
                    onSelectDate = { selectedCalendarDate = it },
                    onBack = { activeTab = DockDestination.HOME },
                    onTaskClick = { taskId -> activeDetailTaskId = taskId },
                    onTaskCompleteToggle = viewModel::triggerCompleteTask,
                    onAddTaskForDate = { dateKey ->
                        quickAddCategoryId = null
                        quickAddDateKey = dateKey
                        quickAddTimeKey = null
                        quickAddDurationMinutes = ScheduleConfig.DEFAULT_DURATION_MINUTES
                        quickAddPriority = null
                        showQuickAdd = true
                    },
                    onCommitTaskOrder = viewModel::commitTaskOrder,
                    onMoveTaskToCategory = viewModel::moveTaskToCategory,
                    onDeleteTask = viewModel::triggerDeleteTask,
                    onCycleTaskPriority = viewModel::cycleTaskPriority,
                    onUpdateTaskPriority = viewModel::updateTaskPriority,
                    onMoveAllOverdueToToday = viewModel::rescheduleAllOverdueToToday,
                    onPlanItClick = { task -> viewModel.proposePlanForTask(task) },
                    onAddTaskInSlot = { dateKey, startTimeKey, durationMins ->
                        quickAddCategoryId = null
                        quickAddDateKey = dateKey
                        quickAddTimeKey = startTimeKey
                        quickAddDurationMinutes = durationMins
                        quickAddPriority = null
                        showQuickAdd = true
                    }
                )

                DockDestination.JOURNAL -> JournalScreen(
                    state = state,
                    showBackButton = false,
                    onBack = { activeTab = DockDestination.HOME },
                    onSaveEntry = { d, o, t -> viewModel.saveJournalEntry(d, o, t, null) },
                    onSaveEntryWithMood = { d, o, t, m -> viewModel.saveJournalEntry(d, o, t, m) },
                    onDeleteEntry = viewModel::deleteJournalEntry
                )

                DockDestination.HUB -> when (hubSubPage) {
                    "ACTIVITY" -> WeeklyActivityScreen(
                        state = state,
                        onBack = { hubSubPage = "NONE" },
                        onOpenCompleted = { hubSubPage = "COMPLETED_FROM_ACTIVITY" },
                        onOpenJournal = {
                            hubSubPage = "NONE"
                            activeTab = DockDestination.JOURNAL
                        }
                    )

                    "COMPLETED_FROM_ACTIVITY" -> CompletedTasksScreen(
                        state = state,
                        onBack = { hubSubPage = "ACTIVITY" },
                        onRestoreTask = viewModel::restoreCompletedTask,
                        onDeleteTask = viewModel::deleteCompletedTaskPermanently,
                        onClearAll = viewModel::clearAllCompleted,
                        onClearOlder = viewModel::clearOlderCompleted,
                        showBackButton = true
                    )

                    "COMPLETED" -> CompletedTasksScreen(
                        state = state,
                        onBack = { hubSubPage = "NONE" },
                        onRestoreTask = viewModel::restoreCompletedTask,
                        onDeleteTask = viewModel::deleteCompletedTaskPermanently,
                        onClearAll = viewModel::clearAllCompleted,
                        onClearOlder = viewModel::clearOlderCompleted,
                        showBackButton = true
                    )

                    else -> HubScreen(
                        state = state,
                        onSetDefaultPriority = viewModel::setDefaultPriority,
                        onSetDefaultReminderOffset = viewModel::setDefaultReminderOffset,
                        onSetThemeMode = viewModel::setThemeMode,
                        onOpenActivity = { hubSubPage = "ACTIVITY" },
                        onOpenCompleted = { hubSubPage = "COMPLETED" },
                        onSetSwipeLeftAction = viewModel::setSwipeLeftAction,
                        onSetSwipeRightAction = viewModel::setSwipeRightAction,
                        onSetPushRemindersEnabled = viewModel::setPushRemindersEnabled,
                        onSetJournalReminderEnabled = viewModel::setJournalReminderEnabled,
                        onSetJournalReminderTime = viewModel::setJournalReminderTime,
                        onExportJson = {
                            exportJsonLauncher.launch("6ty-backup-${DateUtils.todayKey()}.json")
                        },
                        onImportJson = {
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onRequestNotificationPermission = requestNotificationsIfNeeded,
                        notificationsGranted = notificationsGranted,
                        onConnectGoogleCalendar = { launchGCalAuth("connect") },
                        onSyncGoogleCalendarNow = { launchGCalAuth("sync") },
                        onSetGoogleCalendarAutoSync = viewModel::setGCalSyncEnabled,
                        onDisconnectGoogleCalendar = viewModel::disconnectGoogleCalendar
                    )
                }
            }
        }

        FloatingUndoToast(
            banner = state.undoBanner,
            onUndo = viewModel::undoCurrentAction,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 98.dp)
        )

        if (activeDetailTaskId == null) {
            FrostedDock(
                activeTab = activeTab,
                onSelectTab = { nextTab ->
                    activeTab = nextTab
                    if (nextTab != DockDestination.HUB) {
                        hubSubPage = "NONE"
                    }
                },
                onQuickAdd = {
                    quickAddCategoryId = null
                    quickAddDateKey = if (activeTab == DockDestination.CALENDAR) selectedCalendarDate else null
                    quickAddTimeKey = null
                    quickAddDurationMinutes = ScheduleConfig.DEFAULT_DURATION_MINUTES
                    quickAddPriority = null
                    showQuickAdd = true
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        AnimatedVisibility(
            visible = activeDetailTaskId != null && detailTaskSnapshot != null,
            enter = if (reduceMotion) fadeIn(tween(1)) else slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200)),
            exit = if (reduceMotion) fadeOut(tween(1)) else slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(180))
        ) {
            detailTaskSnapshot?.let { snapshot ->
                TaskDetailScreen(
                    taskWithSubTasks = snapshot,
                    categories = state.categories,
                    onBack = { activeDetailTaskId = null },
                    onUpdateTask = viewModel::updateTask,
                    onCompleteToggle = viewModel::triggerCompleteTask,
                    onDeleteTask = viewModel::triggerDeleteTask,
                    onCreateCategoryInline = { name, onCreated ->
                        viewModel.createCategory(name, onCreated = onCreated)
                    },
                    onAddSubTask = viewModel::addSubTask,
                    onToggleSubTask = viewModel::toggleSubTask,
                    onRenameSubTask = viewModel::renameSubTask,
                    onDeleteSubTask = viewModel::deleteSubTask,
                    onReorderSubTasks = viewModel::reorderSubTasks,
                    onRequestNotificationPermission = requestNotificationsIfNeeded
                )
            }
        }

        if (showQuickAdd) {
            QuickAddSheet(
                categories = state.categories,
                preferences = state.preferences,
                preselectedCategoryId = quickAddCategoryId,
                preselectedDateKey = quickAddDateKey,
                preselectedPriority = quickAddPriority,
                preselectedTimeKey = quickAddTimeKey,
                preselectedDurationMinutes = quickAddDurationMinutes,
                onDismiss = { showQuickAdd = false },
                onCreateCategoryInline = { name, onCreated ->
                    viewModel.createCategory(name, onCreated = onCreated)
                },
                onCreateTask = { title, catId, priority, desc, dueDate, dueTime, offset, subs, recurrence, endDate, durationMinutes ->
                    viewModel.createTask(
                        title = title,
                        categoryId = catId,
                        priority = priority,
                        description = desc,
                        dueDate = dueDate,
                        dueTime = dueTime,
                        reminderOffsetMins = offset,
                        subTaskTitles = subs,
                        recurrence = recurrence,
                        recurrenceEndDate = endDate,
                        durationMinutes = durationMinutes
                    )
                },
                onRequestNotificationPermission = requestNotificationsIfNeeded
            )
        }

        planProposal?.let { proposal ->
            PlanPreviewDialog(
                proposal = proposal,
                onAccept = viewModel::acceptPlanProposal,
                onNextSlot = viewModel::proposeNextSlot,
                onAdjust = viewModel::adjustPlanProposal,
                onCancel = viewModel::dismissPlanProposal
            )
        }

        if (showRemindersSheet) {
            UpcomingRemindersSheet(
                reminders = state.upcomingReminders,
                onDismiss = { showRemindersSheet = false },
                onOpenTask = { taskId -> activeDetailTaskId = taskId }
            )
        }

        SixtySplashOverlay(
            visible = showSplash,
            onFinished = { showSplash = false }
        )
    }
}
