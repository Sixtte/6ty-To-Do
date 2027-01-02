package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.data.AppPreferences
import com.example.data.CategoryEntity
import com.example.data.DateUtils
import com.example.data.JournalEntryEntity
import com.example.data.Priority
import com.example.data.RecurrenceRule
import com.example.data.SubTaskEntity
import com.example.data.SwipeAction
import com.example.data.TaskDueFilter
import com.example.data.TaskEntity
import com.example.data.TaskGrouping
import com.example.data.TaskSortOrder
import com.example.data.TaskViewLayout
import com.example.data.TaskWithSubTasks
import com.example.data.ThemeMode
import com.example.ui.HomeUiState
import com.example.ui.QuickFilter
import com.example.ui.components.DockDestination
import com.example.ui.components.FloatingUndoToast
import com.example.ui.components.FrostedDock
import com.example.ui.components.SixtyDatePickerDialog
import com.example.ui.components.SixtyTimePickerDialog
import com.example.ui.components.UndoBannerState
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CompletedTasksScreen
import com.example.ui.screens.DeleteCategoryDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.JournalOptInDialog
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.QuickAddSheet
import com.example.ui.screens.TaskDetailScreen
import com.example.ui.screens.WeeklyActivityScreen
import com.example.ui.theme.SixtyTheme
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SixtyUiJourneyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleCategories = listOf(
        CategoryEntity("c1", "Work Projects", 0.0, "2026-12-20T00:00:00.000Z"),
        CategoryEntity("c2", "Personal", 1.0, "2026-12-20T00:00:00.000Z")
    )

    private val sampleTasks = listOf(
        TaskWithSubTasks(
            task = TaskEntity(
                id = "t1",
                categoryId = "c1",
                title = "Finalize brief",
                description = "Include Q4 targets and owner sign-off",
                priority = Priority.RED.dbValue,
                dueDate = "2026-12-20",
                dueTime = "10:00",
                sortOrder = 0.0,
                createdAt = "2026-12-20T00:00:00.000Z"
            ),
            subTasks = listOf(SubTaskEntity("s1", "t1", "Check KPIs", false, 0.0))
        ),
        TaskWithSubTasks(
            task = TaskEntity(
                id = "t2",
                categoryId = "c1",
                title = "Team standup",
                priority = Priority.AMBER.dbValue,
                dueDate = "2026-12-20",
                dueTime = "11:30",
                sortOrder = 1.0,
                createdAt = "2026-12-20T00:00:00.000Z"
            )
        ),
        TaskWithSubTasks(
            task = TaskEntity(
                id = "t3",
                categoryId = "c2",
                title = "Water plants",
                priority = Priority.GREEN.dbValue,
                dueDate = "2026-12-21",
                sortOrder = 0.0,
                createdAt = "2026-12-20T00:00:00.000Z"
            )
        )
    )

    @Test
    fun homeScreen_blankFirstLaunch_displaysEmptyStateAndCreatesCategory() {
        var createdName: String? = null
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(isLoaded = true),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = { createdName = it },
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_brand_logo").assertIsDisplayed()
        composeTestRule.onNodeWithText("6ty Second Planning").assertDoesNotExist()
        composeTestRule.onNodeWithText("Start with your first task").assertIsDisplayed()
        composeTestRule.onNodeWithTag("empty_create_category_button").assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.onNodeWithTag("category_name_input").performTextInput("Errands")
        composeTestRule.mainClock.advanceTimeBy(150)
        composeTestRule.onNodeWithTag("category_confirm_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        assertEquals("Errands", createdName)
    }

    @Test
    fun createCategoryDialog_createsTrimmedCategoryName() {
        var createdName: String? = null
        composeTestRule.setContent {
            SixtyTheme(darkTheme = true) {
                com.example.ui.screens.CreateCategoryDialog(
                    onDismiss = {},
                    onCreate = { createdName = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_name_input").performTextInput("  Errands  ")
        composeTestRule.onNodeWithTag("category_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Errands", createdName)
    }

    @Test
    fun homeScreen_searchPriorityFilterAndThemeToggleWork() {
        var toggledDark = false
        composeTestRule.setContent {
            var state by remember {
                mutableStateOf(
                    HomeUiState(
                        categories = sampleCategories,
                        activeTasks = sampleTasks,
                        preferences = AppPreferences(taskViewLayout = TaskViewLayout.LIST),
                        isLoaded = true
                    )
                )
            }
            SixtyTheme(darkTheme = state.preferences.themeMode == ThemeMode.DARK) {
                HomeScreen(
                    state = state,
                    onSearchChange = { q -> state = state.copy(searchQuery = q) },
                    onFilterChange = { f -> state = state.copy(activeFilter = f) },
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {
                        toggledDark = true
                        state = state.copy(
                            preferences = state.preferences.copy(
                                themeMode = if (state.preferences.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                            )
                        )
                    },
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("task_row_t1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_priority_badge_t1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_description_t1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_row_t2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_description_t2", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("task_row_t3").assertIsDisplayed()

        // Filter bar keeps All + priorities only (no category filter chips)
        composeTestRule.onNodeWithTag("filter_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_high").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_medium").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_low").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_none").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_cat_c1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("filter_cat_c2").assertDoesNotExist()

        // Filter by High priority -> only Finalize brief remains
        composeTestRule.onNodeWithTag("filter_high").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("task_row_t1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_row_t2").assertDoesNotExist()
        composeTestRule.onNodeWithTag("task_row_t3").assertDoesNotExist()

        // Reset to All, expand search from header button, and search by sub-task text "KPIs"
        composeTestRule.onNodeWithTag("filter_all").performClick()
        composeTestRule.onNodeWithTag("home_search_toggle_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_search_input").performTextInput("KPIs")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("task_row_t1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_row_t2").assertDoesNotExist()

        // Toggle dark mode from Home header
        composeTestRule.onNodeWithTag("home_theme_toggle_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(toggledDark)
    }

    @Test
    fun floatingDock_switchesBetweenHomeCalendarQuickAddActivityAndHub() {
        var quickAddCount = 0
        composeTestRule.setContent {
            var tab by remember { mutableStateOf(DockDestination.HOME) }
            SixtyTheme(darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FrostedDock(
                        activeTab = tab,
                        onSelectTab = { tab = it },
                        onQuickAdd = { quickAddCount++ },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_nav_bar").assertIsDisplayed()

        // Detached New Task (+) circle sits cleanly on the right-hand side of the bar
        val barBounds = composeTestRule.onNodeWithTag("floating_nav_bar").getUnclippedBoundsInRoot()
        val addBounds = composeTestRule.onNodeWithTag("dock_quick_add").getUnclippedBoundsInRoot()
        val hubBounds = composeTestRule.onNodeWithTag("dock_hub").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected + button on the right of nav tabs: hubRight=${hubBounds.right} addLeft=${addBounds.left}",
            addBounds.left >= hubBounds.right
        )
        assertTrue(
            "Expected + button aligned with right edge of nav bar: barRight=${barBounds.right} addRight=${addBounds.right}",
            kotlin.math.abs(barBounds.right.value - addBounds.right.value) <= 2f
        )

        composeTestRule.onNodeWithTag("dock_calendar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Calendar").assertIsSelected()

        composeTestRule.onNodeWithTag("dock_quick_add").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, quickAddCount)

        composeTestRule.onNodeWithTag("dock_journal").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Journal").assertIsSelected()

        composeTestRule.onNodeWithTag("dock_hub").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Hub").assertIsSelected()
    }

    @Test
    fun calendarScreen_displaysBlueRibbonsAndUpcomingTasksChronologically() {
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                CalendarScreen(
                    state = HomeUiState(categories = sampleCategories, activeTasks = sampleTasks, isLoaded = true),
                    selectedDateKey = "2026-12-20",
                    onSelectDate = {},
                    onBack = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onAddTaskForDate = {},
                    onCommitTaskOrder = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Su").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dec 2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("Upcoming Tasks").assertIsDisplayed()

        // Blue ribbon indicators appear only on dates with scheduled tasks
        composeTestRule.onNodeWithTag("calendar_ribbon_2026-12-20", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("calendar_ribbon_2026-12-21", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("calendar_ribbon_2026-12-22", useUnmergedTree = true).assertDoesNotExist()

        // Both dates appear chronologically from soonest onwards
        val scroller = composeTestRule.onNode(hasScrollToNodeAction())
        scroller.performScrollToNode(hasTestTag("calendar_group_header_2026-12-21"))
        val firstHeader = composeTestRule.onNodeWithTag("calendar_group_header_2026-12-20")
        val secondHeader = composeTestRule.onNodeWithTag("calendar_group_header_2026-12-21")
        firstHeader.assertIsDisplayed()
        secondHeader.assertIsDisplayed()
        assertTrue(firstHeader.getUnclippedBoundsInRoot().top < secondHeader.getUnclippedBoundsInRoot().top)
        composeTestRule.onNodeWithTag("task_row_t1").assertIsDisplayed()
        scroller.performScrollToNode(hasTestTag("task_row_t3"))
        composeTestRule.onNodeWithTag("task_row_t3").assertIsDisplayed()

        scroller.performScrollToNode(hasTestTag("calendar_next_month"))
        composeTestRule.onNodeWithTag("calendar_next_month").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Jan 2027").assertIsDisplayed()
    }

    @Test
    fun sixtyPickers_selectDateAndTimeReturnFormattedKeys() {
        var pickedDate: String? = null
        var pickedTime: String? = null
        var showDate by mutableStateOf(true)
        var showTime by mutableStateOf(false)

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                if (showDate) {
                    SixtyDatePickerDialog(
                        initialDateKey = DateUtils.todayKey(),
                        onDismiss = { showDate = false },
                        onConfirm = {
                            pickedDate = it
                            showDate = false
                            showTime = true
                        }
                    )
                }
                if (showTime) {
                    SixtyTimePickerDialog(
                        initialTimeKey = "09:00",
                        onDismiss = { showTime = false },
                        onConfirm = {
                            pickedTime = it
                            showTime = false
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sixty_date_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("date_picker_tomorrow").performClick()
        composeTestRule.onNodeWithTag("date_picker_confirm").performClick()
        composeTestRule.waitForIdle()
        assertEquals(DateUtils.plusDaysKey(DateUtils.todayKey(), 1), pickedDate)

        composeTestRule.onNodeWithTag("sixty_time_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("9 AM").assertDoesNotExist()
        composeTestRule.onNodeWithText("12 PM").assertDoesNotExist()
        composeTestRule.onNodeWithText("3 PM").assertDoesNotExist()
        composeTestRule.onNodeWithText("6 PM").assertDoesNotExist()
        composeTestRule.onNodeWithTag("time_picker_min_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("time_picker_min_15").assertIsDisplayed()
        composeTestRule.onNodeWithTag("time_picker_min_30").assertIsDisplayed()
        composeTestRule.onNodeWithTag("time_picker_min_45").assertIsDisplayed()
        composeTestRule.onNodeWithTag("time_picker_pm").performClick()
        composeTestRule.onNodeWithTag("time_picker_min_30").performClick()
        composeTestRule.onNodeWithTag("time_picker_confirm").performClick()
        composeTestRule.waitForIdle()
        assertEquals("21:30", pickedTime)
    }

    @Test
    fun completedTasksScreen_asTopLevelTab_hidesBackButtonAndDisplaysTasks() {
        val completedTask = sampleTasks.first().copy(
            task = sampleTasks.first().task.copy(
                isCompleted = true,
                completedAt = "2026-12-20T12:00:00.000Z"
            )
        )
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                CompletedTasksScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        completedTasks = listOf(completedTask),
                        isLoaded = true
                    ),
                    onBack = {},
                    onRestoreTask = {},
                    onDeleteTask = {},
                    onClearAll = {},
                    showBackButton = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("completed_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("completed_back_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Finalize brief").assertIsDisplayed()
    }

    @Test
    fun hubScreen_themeModeSelectorUpdatesToDarkAndSystem() {
        val selectedModes = mutableListOf<ThemeMode>()
        composeTestRule.setContent {
            var prefs by remember { mutableStateOf(AppPreferences(themeMode = ThemeMode.LIGHT)) }
            SixtyTheme(darkTheme = prefs.themeMode == ThemeMode.DARK) {
                HubScreen(
                    state = HomeUiState(categories = sampleCategories, activeTasks = sampleTasks, preferences = prefs, isLoaded = true),
                    onSetDefaultPriority = {},
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {
                        selectedModes.add(it)
                        prefs = prefs.copy(themeMode = it)
                    },
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = {},
                    notificationsGranted = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_completed_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_categories_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_row_appearance").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_mode_dark").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_mode_system").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(ThemeMode.DARK, ThemeMode.SYSTEM), selectedModes)
    }

    @Test
    fun taskDetail_prioritySwitchAndSubTaskAddWork() {
        var latestPriority: String? = null
        var addedSubTitle: String? = null

        composeTestRule.setContent {
            SixtyTheme(darkTheme = true) {
                TaskDetailScreen(
                    taskWithSubTasks = sampleTasks.first(),
                    categories = sampleCategories,
                    onBack = {},
                    onUpdateTask = { latestPriority = it.priority },
                    onCompleteToggle = {},
                    onDeleteTask = {},
                    onCreateCategoryInline = { _, _ -> },
                    onAddSubTask = { _, title -> addedSubTitle = title },
                    onToggleSubTask = {},
                    onRenameSubTask = { _, _ -> },
                    onDeleteSubTask = {},
                    onReorderSubTasks = {},
                    onRequestNotificationPermission = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_priority_green").performClick()
        composeTestRule.waitForIdle()
        assertEquals(Priority.GREEN.dbValue, latestPriority)

        composeTestRule.onNodeWithTag("detail_new_subtask_input").performScrollTo().performTextInput("Send recap")
        composeTestRule.onNodeWithTag("detail_add_subtask_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Send recap", addedSubTitle)
    }

    @Test
    fun floatingUndoToast_displaysAndTriggersUndoCallback() {
        var undoClicked = false
        composeTestRule.setContent {
            SixtyTheme(darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FloatingUndoToast(
                        banner = UndoBannerState("u1", "Completed \"Finalize brief\""),
                        onUndo = { undoClicked = true },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("undo_toast").assertIsDisplayed()
        composeTestRule.onNodeWithTag("undo_toast_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(undoClicked)
    }

    @Test
    fun homeScreen_swipeCategoryHeader_managesRenameMoveAndDelete() {
        var renamedTo: Pair<String, String>? = null
        var movedDelta: Pair<String, Int>? = null
        var movedFromTo: Pair<String, String?>? = null
        var deletedWithTasksId: String? = null
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        activeTasks = sampleTasks,
                        preferences = AppPreferences(
                            swipeLeftAction = SwipeAction.DELETE,
                            swipeRightAction = SwipeAction.MANAGE,
                            taskViewLayout = TaskViewLayout.LIST
                        ),
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, catId, delta -> movedDelta = catId to delta },
                    onRenameCategory = { cat, newName -> renamedTo = cat.id to newName },
                    onDeleteCategoryMoveTasks = { catId, targetId -> movedFromTo = catId to targetId },
                    onDeleteCategoryWithTasks = { catId -> deletedWithTasksId = catId }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Inline bin icon is gone on Home
        composeTestRule.onNodeWithTag("delete_category_c1").assertDoesNotExist()

        // Swipe right (configured to Manage) -> Move down
        composeTestRule.onNodeWithTag("category_header_c1").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("manage_category_move_down").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("c1" to 1, movedDelta)

        // Swipe right -> Rename
        composeTestRule.onNodeWithTag("category_header_c1").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("manage_category_rename").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_name_input").performTextReplacement("Work Q4")
        composeTestRule.onNodeWithTag("category_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("c1" to "Work Q4", renamedTo)

        // Swipe left (configured to Delete) -> Move tasks to chosen category ("c2")
        composeTestRule.onNodeWithTag("category_header_c1").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("delete_category_with_tasks_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("delete_category_option_c2").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("delete_category_confirm_move_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("c1" to "c2", movedFromTo)

        // Swipe left -> Select Unassigned and confirm Delete & unassign
        composeTestRule.onNodeWithTag("category_header_c1").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("delete_category_option_unassigned").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("delete_category_confirm_move_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("c1" to null, movedFromTo)
        assertEquals(null, deletedWithTasksId)
    }

    @Test
    fun homeScreen_swipeTaskRow_triggersUnifiedActionsAndManageDialog() {
        var completedTaskId: String? = null
        var deletedTaskId: String? = null
        var updatedPriority: Pair<String, Priority>? = null
        var prefs by mutableStateOf(
            AppPreferences(
                swipeLeftAction = SwipeAction.DELETE,
                swipeRightAction = SwipeAction.COMPLETE,
                taskViewLayout = TaskViewLayout.LIST
            )
        )
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        activeTasks = sampleTasks,
                        preferences = prefs,
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = { completedTaskId = it.id },
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> },
                    onDeleteTask = { deletedTaskId = it.task.id },
                    onUpdateTaskPriority = { task, prio -> updatedPriority = task.id to prio }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Swipe right = Complete on task
        composeTestRule.onNodeWithTag("task_row_t1").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertEquals("t1", completedTaskId)

        // Complete is ignored on category headers
        completedTaskId = null
        composeTestRule.onNodeWithTag("category_header_c1").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertEquals(null, completedTaskId)

        // Swipe left = Delete on task
        composeTestRule.onNodeWithTag("task_row_t2").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        assertEquals("t2", deletedTaskId)

        // Reconfigure right swipe to Manage and left swipe to None
        composeTestRule.runOnIdle {
            prefs = prefs.copy(
                swipeLeftAction = SwipeAction.NONE,
                swipeRightAction = SwipeAction.MANAGE
            )
            deletedTaskId = null
        }
        composeTestRule.waitForIdle()

        // Swipe right opens ManageTaskDialog -> Change priority -> select Low
        composeTestRule.onNodeWithTag("task_row_t1").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("manage_task_priority").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("priority_option_green").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("t1" to Priority.GREEN, updatedPriority)

        // Swipe left = None does nothing
        composeTestRule.onNodeWithTag("task_row_t1").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        assertEquals(null, deletedTaskId)
    }

    @Test
    fun hubScreen_unifiedSwipeActionSettingsUpdateBothDirections() {
        var swipeLeft: SwipeAction? = null
        var swipeRight: SwipeAction? = null

        composeTestRule.setContent {
            var prefs by remember { mutableStateOf(AppPreferences()) }
            SixtyTheme(darkTheme = false) {
                HubScreen(
                    state = HomeUiState(categories = sampleCategories, activeTasks = sampleTasks, preferences = prefs, isLoaded = true),
                    onSetDefaultPriority = {},
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {},
                    onSetSwipeLeftAction = {
                        swipeLeft = it
                        prefs = prefs.copy(swipeLeftAction = it)
                    },
                    onSetSwipeRightAction = {
                        swipeRight = it
                        prefs = prefs.copy(swipeRightAction = it)
                    },
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = {},
                    notificationsGranted = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_row_defaults_swipe").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("swipe_left_none").assertDoesNotExist()
        composeTestRule.onNodeWithTag("swipe_right_none").assertDoesNotExist()
        composeTestRule.onNodeWithTag("swipe_left_move").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("swipe_right_complete").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(SwipeAction.MOVE, swipeLeft)
        assertEquals(SwipeAction.COMPLETE, swipeRight)
    }

    @Test
    fun weeklyActivityScreen_displaysStatsTogglesPrioritiesAndOpensCompleted() {
        val today = DateUtils.todayKey()
        val yesterday = DateUtils.plusDaysKey(today, -1)
        val completedSample = listOf(
            TaskWithSubTasks(
                task = TaskEntity(
                    id = "d1",
                    categoryId = "c1",
                    title = "Ship quarterly deck",
                    priority = Priority.RED.dbValue,
                    isCompleted = true,
                    completedAt = "${today}T10:00:00.000Z",
                    createdAt = "${today}T08:00:00.000Z"
                )
            ),
            TaskWithSubTasks(
                task = TaskEntity(
                    id = "d2",
                    categoryId = "c2",
                    title = "Morning run",
                    priority = Priority.AMBER.dbValue,
                    isCompleted = true,
                    completedAt = "${yesterday}T07:30:00.000Z",
                    createdAt = "${yesterday}T06:00:00.000Z"
                )
            )
        )
        var openedCompleted = false

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                WeeklyActivityScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        activeTasks = sampleTasks,
                        completedTasks = completedSample,
                        isLoaded = true
                    ),
                    onOpenCompleted = { openedCompleted = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("activity_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_streak_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_list")
            .performScrollToNode(hasTestTag("activity_weekly_chart_card"))
        composeTestRule.onNodeWithTag("activity_weekly_chart_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_list")
            .performScrollToNode(hasTestTag("activity_priority_card"))
        composeTestRule.onNodeWithTag("activity_priority_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_priority_mode_open").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("activity_list")
            .performScrollToNode(hasTestTag("activity_category_card"))
        composeTestRule.onNodeWithTag("activity_category_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_list")
            .performScrollToNode(hasTestTag("activity_badges_card"))
        composeTestRule.onNodeWithTag("activity_badges_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_list")
            .performScrollToNode(hasTestTag("activity_open_completed_row"))
        composeTestRule.onNodeWithTag("activity_open_completed_row").performClick()
        composeTestRule.waitForIdle()
        assertTrue(openedCompleted)
    }

    @Test
    fun quickAddSheet_isConsolidatedAndScheduleIconOpensDateTimeAndRepeat() {
        var createdTitle: String? = null
        var createdRecurrence: RecurrenceRule? = null
        var createdSubTasks: List<String>? = null
        var dismissed = false

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                QuickAddSheet(
                    categories = sampleCategories,
                    preferences = AppPreferences(),
                    preselectedCategoryId = "c1",
                    preselectedDateKey = null,
                    onDismiss = { dismissed = true },
                    onCreateCategoryInline = { _, _ -> },
                    onCreateTask = { title, _, _, _, _, _, _, subs, recurrence, _, _ ->
                        createdTitle = title
                        createdSubTasks = subs
                        createdRecurrence = recurrence
                    },
                    onRequestNotificationPermission = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Main fields present; sub-tasks and keep-open toggle removed
        composeTestRule.onNodeWithTag("quick_add_title_input").assertIsDisplayed().performTextInput("Buy flowers")
        composeTestRule.onNodeWithTag("quick_add_priority_red").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_description_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_subtask_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_add_keep_open_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_add_date_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_add_time_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_add_repeat_button").assertDoesNotExist()

        // Singular calendar icon opens schedule & repeat dialog
        composeTestRule.onNodeWithTag("quick_add_schedule_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_add_schedule_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_date_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_time_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_repeat_daily").performClick()
        composeTestRule.onNodeWithTag("quick_add_schedule_done").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_add_schedule_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Buy flowers", createdTitle)
        assertEquals(RecurrenceRule.DAILY, createdRecurrence)
        assertEquals(emptyList<String>(), createdSubTasks)
        assertTrue(dismissed)
    }

    @Test
    fun hubScreen_hidesNoneSwipeActionAndTogglesPushRemindersSwitch() {
        var pushRemindersValue: Boolean? = null

        composeTestRule.setContent {
            var prefs by remember { mutableStateOf(AppPreferences(pushRemindersEnabled = true)) }
            SixtyTheme(darkTheme = false) {
                HubScreen(
                    state = HomeUiState(categories = sampleCategories, activeTasks = sampleTasks, preferences = prefs, isLoaded = true),
                    onSetDefaultPriority = {},
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {},
                    onSetPushRemindersEnabled = { enabled ->
                        pushRemindersValue = enabled
                        prefs = prefs.copy(pushRemindersEnabled = enabled)
                    },
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = {},
                    notificationsGranted = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("swipe_left_none").assertDoesNotExist()
        composeTestRule.onNodeWithTag("swipe_right_none").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_row_reminders").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_push_reminders_switch").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(false, pushRemindersValue)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
    fun calendarScreen_emptyAddButtonFitsAboveFloatingDockOnCompactScreen() {
        val today = DateUtils.todayKey()
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CalendarScreen(
                        state = HomeUiState(categories = emptyList(), activeTasks = emptyList(), isLoaded = true),
                        selectedDateKey = today,
                        onSelectDate = {},
                        onBack = {},
                        onTaskClick = {},
                        onTaskCompleteToggle = {},
                        onAddTaskForDate = {},
                        onCommitTaskOrder = { _, _ -> }
                    )
                    FrostedDock(
                        activeTab = DockDestination.CALENDAR,
                        onSelectTab = {},
                        onQuickAdd = {},
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Clear schedule").assertIsDisplayed()
        composeTestRule.onNodeWithText("No upcoming tasks scheduled yet.").assertIsDisplayed()

        val addButtonBounds = composeTestRule.onNodeWithTag("calendar_empty_add_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val dockBounds = composeTestRule.onNodeWithTag("floating_nav_bar")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Expected calendar add button bottom (${addButtonBounds.bottom}) to sit above dock top (${dockBounds.top})",
            addButtonBounds.bottom <= dockBounds.top
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
    fun calendarScreen_emptyCardFullTextAndFitsAboveDockOnSixWeekMonth() {
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CalendarScreen(
                        state = HomeUiState(categories = emptyList(), activeTasks = emptyList(), isLoaded = true),
                        selectedDateKey = "2026-11-15",
                        onSelectDate = {},
                        onBack = {},
                        onTaskClick = {},
                        onTaskCompleteToggle = {},
                        onAddTaskForDate = {},
                        onCommitTaskOrder = { _, _ -> }
                    )
                    FrostedDock(
                        activeTab = DockDestination.CALENDAR,
                        onSelectTab = {},
                        onQuickAdd = {},
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Nov 2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear schedule").assertIsDisplayed()
        composeTestRule.onNodeWithText("No upcoming tasks scheduled yet.").assertIsDisplayed()

        val addButtonBounds = composeTestRule.onNodeWithTag("calendar_empty_add_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val dockBounds = composeTestRule.onNodeWithTag("floating_nav_bar")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Expected calendar add button bottom (${addButtonBounds.bottom}) to sit above dock top (${dockBounds.top}) on 6-week month",
            addButtonBounds.bottom <= dockBounds.top
        )
    }

    @Test
    fun homeScreen_dragAndDropRepositionsTasksInSameCategory() {
        val now = "2026-12-20T00:00:00.000Z"
        val cats = listOf(CategoryEntity("c1", "Work", 0.0, now))
        val tasks = listOf(
            TaskWithSubTasks(TaskEntity("t1", "c1", "First task", priority = Priority.AMBER.dbValue, sortOrder = 0.0, createdAt = now)),
            TaskWithSubTasks(TaskEntity("t2", "c1", "Second task", priority = Priority.AMBER.dbValue, sortOrder = 1.0, createdAt = now)),
            TaskWithSubTasks(TaskEntity("t3", "c1", "Third task", priority = Priority.AMBER.dbValue, sortOrder = 2.0, createdAt = now))
        )
        var committedCatId: String? = null
        var committedOrder: List<String>? = null

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = cats,
                        activeTasks = tasks,
                        preferences = AppPreferences(taskViewLayout = TaskViewLayout.LIST),
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { catId, ordered ->
                        committedCatId = catId
                        committedOrder = ordered.map { it.id }
                    },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        val firstBounds = composeTestRule.onNodeWithTag("task_row_t1").getUnclippedBoundsInRoot()
        val thirdBounds = composeTestRule.onNodeWithTag("task_row_t3").getUnclippedBoundsInRoot()
        val dragDeltaY = with(composeTestRule.density) {
            (firstBounds.top + 8.dp).toPx() - ((thirdBounds.top + thirdBounds.bottom) / 2f).toPx()
        }

        // Long-press the third task and drag it smoothly above the first task
        composeTestRule.onNodeWithTag("task_row_t3").performTouchInput {
            down(center)
            advanceEventTime(600L)
            val steps = 8
            val stepY = dragDeltaY / steps
            repeat(steps) {
                moveBy(androidx.compose.ui.geometry.Offset(0f, stepY), delayMillis = 20L)
            }
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals("c1", committedCatId)
        assertEquals(listOf("t3", "t1", "t2"), committedOrder)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
    fun homeScreen_startsAtTopAfterInitialAsyncLoad() {
        val now = "2026-12-20T00:00:00.000Z"
        val cats = (1..3).map { i -> CategoryEntity("c$i", "Category $i", i.toDouble(), now) }
        val tasks = cats.flatMapIndexed { catIdx, cat ->
            (1..6).map { taskIdx ->
                TaskWithSubTasks(
                    TaskEntity(
                        id = "t_${catIdx}_$taskIdx",
                        categoryId = cat.id,
                        title = "Task ${cat.name} #$taskIdx",
                        priority = Priority.AMBER.dbValue,
                        sortOrder = taskIdx.toDouble(),
                        createdAt = now
                    )
                )
            }
        }
        var uiState by mutableStateOf(HomeUiState(isLoaded = false))

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = uiState,
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Simulate Room emitting categories and tasks after the initial empty frame
        uiState = HomeUiState(
            categories = cats,
            activeTasks = tasks,
            preferences = AppPreferences(taskViewLayout = TaskViewLayout.LIST),
            isLoaded = true
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("category_header_c1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_row_t_0_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_add_category_button").assertDoesNotExist()
    }

    @Test
    fun hubScreen_pushRemindersDefaultsOffAndRequestsPermissionWhenDenied() {
        var permissionRequested = 0
        var setEnabledCalls = mutableListOf<Boolean>()

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HubScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        activeTasks = sampleTasks,
                        preferences = AppPreferences(),
                        isLoaded = true
                    ),
                    onSetDefaultPriority = {},
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {},
                    onSetPushRemindersEnabled = { setEnabledCalls.add(it) },
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = { permissionRequested++ },
                    notificationsGranted = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hub_row_reminders").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_push_reminders_switch")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, permissionRequested)
        assertTrue(setEnabledCalls.isEmpty())
    }

    @Test
    fun homeScreen_dragAndDropReordersCategories() {
        val now = "2026-12-20T00:00:00.000Z"
        val cats = listOf(
            CategoryEntity("c1", "Work", 0.0, now),
            CategoryEntity("c2", "Personal", 1.0, now),
            CategoryEntity("c3", "Errands", 2.0, now)
        )
        var reorderedIds: List<String>? = null

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = cats,
                        activeTasks = emptyList(),
                        preferences = AppPreferences(taskViewLayout = TaskViewLayout.LIST),
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = { ordered -> reorderedIds = ordered.map { it.id } },
                    onMoveCategoryUpDown = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        val firstBounds = composeTestRule.onNodeWithTag("category_header_c1").getUnclippedBoundsInRoot()
        val thirdBounds = composeTestRule.onNodeWithTag("category_header_c3").getUnclippedBoundsInRoot()
        val dragDeltaY = with(composeTestRule.density) {
            (thirdBounds.bottom - 4.dp).toPx() - ((firstBounds.top + firstBounds.bottom) / 2f).toPx()
        }

        composeTestRule.onNodeWithTag("category_header_c1").performTouchInput {
            down(center)
            advanceEventTime(600L)
            val steps = 8
            val stepY = dragDeltaY / steps
            repeat(steps) {
                moveBy(androidx.compose.ui.geometry.Offset(0f, stepY), delayMillis = 20L)
            }
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals(listOf("c2", "c3", "c1"), reorderedIds)
    }

    @Test
    fun deleteCategoryDialog_picksDestinationCategoryOrUnassigned() {
        val now = "2026-12-20T00:00:00.000Z"
        val source = CategoryEntity("c1", "Work", 0.0, now)
        val others = listOf(
            CategoryEntity("c2", "Personal", 1.0, now),
            CategoryEntity("c3", "Home", 2.0, now)
        )
        val selectedTargets = mutableListOf<String?>()

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                DeleteCategoryDialog(
                    category = source,
                    taskCount = 2,
                    otherCategories = others,
                    onDismiss = {},
                    onMoveTasksAndDelete = { selectedTargets.add(it) },
                    onDeleteEmptyCategory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("delete_category_option_c3").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Move & delete").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_category_confirm_move_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("delete_category_option_unassigned").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Delete & unassign").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_category_confirm_move_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf<String?>("c3", null), selectedTargets)
    }

    @Test
    fun priorityNone_filterHidesBadgeDefaultsInQuickAddAndAwards5Xp() {
        val now = DateUtils.nowIsoUtc()
        val cat = CategoryEntity("c1", "General", 0.0, now)
        val noneTask = TaskWithSubTasks(
            TaskEntity("tnone", "c1", "Water plants", priority = Priority.NONE.dbValue, sortOrder = 0.0, createdAt = now)
        )
        val highTask = TaskWithSubTasks(
            TaskEntity("thigh", "c1", "Pay rent", priority = Priority.RED.dbValue, sortOrder = 1.0, createdAt = now)
        )
        val completedNone = noneTask.copy(
            task = noneTask.task.copy(id = "tdone", isCompleted = true, completedAt = now)
        )

        val state = HomeUiState(
            categories = listOf(cat),
            activeTasks = listOf(noneTask, highTask),
            completedTasks = listOf(completedNone),
            preferences = AppPreferences(taskViewLayout = TaskViewLayout.LIST),
            isLoaded = true
        )
        assertEquals(5, state.totalXp)
        assertEquals(5, state.weeklyXp)

        var selectedFilter: QuickFilter? = null
        var createdPriority: Priority? = null
        var showQuickAdd by mutableStateOf(false)

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                if (showQuickAdd) {
                    QuickAddSheet(
                        categories = listOf(cat),
                        preferences = AppPreferences(),
                        preselectedCategoryId = "c1",
                        preselectedDateKey = null,
                        onDismiss = { showQuickAdd = false },
                        onCreateCategoryInline = { _, _ -> },
                        onCreateTask = { _, _, p, _, _, _, _, _, _, _, _ -> createdPriority = p },
                        onRequestNotificationPermission = {}
                    )
                } else {
                    HomeScreen(
                        state = state,
                        onSearchChange = {},
                        onFilterChange = { selectedFilter = it },
                        onTaskClick = {},
                        onTaskCompleteToggle = {},
                        onCreateCategory = {},
                        onOpenQuickAdd = { showQuickAdd = true },
                        onOpenReminders = {},
                        onToggleDarkMode = {},
                        onCommitTaskOrder = { _, _ -> },
                        onMoveTaskToCategory = { _, _, _ -> },
                        onMoveTaskUpDown = { _, _, _, _ -> },
                        onReorderCategories = {},
                        onMoveCategoryUpDown = { _, _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // None task shows no priority badge while High task still shows its badge
        composeTestRule.onNodeWithTag("task_row_tnone").assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_priority_badge_tnone", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("task_priority_badge_thigh", useUnmergedTree = true).assertIsDisplayed()

        // Filter bar includes None chip directly without scrolling
        composeTestRule.onNodeWithTag("filter_none").assertIsDisplayed().performClick()
        assertEquals(QuickFilter.ByPriority(Priority.NONE), selectedFilter)

        // Quick Add defaults new tasks to Priority.NONE
        showQuickAdd = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_add_title_input").performTextInput("Read book")
        composeTestRule.onNodeWithTag("quick_add_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(Priority.NONE, createdPriority)
    }

    @Test
    fun hubScreen_showsNoneAsDefaultPriorityOption() {
        var picked: Priority? = null
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HubScreen(
                    state = HomeUiState(preferences = AppPreferences(), isLoaded = true),
                    onSetDefaultPriority = { picked = it },
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {},
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = {},
                    notificationsGranted = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hub_row_defaults_swipe").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_default_priority_none").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hub_default_priority_red").performClick()
        composeTestRule.waitForIdle()
        assertEquals(Priority.RED, picked)
    }

    @Test
    fun journalOptInDialog_enableAndNotNowCallbacksWork() {
        var enabledCount = 0
        var dismissedCount = 0
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                JournalOptInDialog(
                    onEnable = { enabledCount++ },
                    onNotNow = { dismissedCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("journal_opt_in_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_opt_in_enable").performClick()
        composeTestRule.onNodeWithTag("journal_opt_in_not_now").performClick()

        assertEquals(1, enabledCount)
        assertEquals(1, dismissedCount)
    }

    @Test
    fun homeScreen_journalCardRemovedBecauseJournalLivesInNavBar() {
        var prefs by mutableStateOf(AppPreferences(journalEnabled = false))

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        activeTasks = sampleTasks,
                        preferences = prefs,
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Brand wordmark sits beside the top-left arch logo
        val logoBounds = composeTestRule.onNodeWithTag("home_brand_logo").getUnclippedBoundsInRoot()
        val titleBounds = composeTestRule.onNodeWithTag("home_brand_title").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("Expected Sydue title to sit right of arch logo", titleBounds.left >= logoBounds.right)

        // Home no longer shows the Gratitude Journal card regardless of preference
        composeTestRule.onNodeWithTag("home_journal_card").assertDoesNotExist()
        prefs = prefs.copy(journalEnabled = true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_journal_card").assertDoesNotExist()
    }

    @Test
    fun hubScreen_remindersSheetHasJournalReminderWithoutDisableToggle() {
        var reminderToggleValue: Boolean? = null

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HubScreen(
                    state = HomeUiState(
                        preferences = AppPreferences(journalEnabled = true, journalReminderEnabled = false, journalReminderTime = "20:00"),
                        isLoaded = true
                    ),
                    onSetDefaultPriority = {},
                    onSetDefaultReminderOffset = {},
                    onSetThemeMode = {},
                    onExportJson = {},
                    onImportJson = {},
                    onRequestNotificationPermission = {},
                    notificationsGranted = true,
                    onSetJournalReminderEnabled = { reminderToggleValue = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hub_journal_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_open_journal_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_row_reminders").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_journal_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_journal_reminder_switch").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, reminderToggleValue)
    }

    @Test
    fun activityScreen_journalCardAlwaysVisibleEvenWhenLegacyPrefFalse() {
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                WeeklyActivityScreen(
                    state = HomeUiState(
                        preferences = AppPreferences(journalEnabled = false),
                        isLoaded = true
                    ),
                    onOpenJournal = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("activity_list")
            .performScrollToNode(hasTestTag("activity_journal_card"))
        composeTestRule.onNodeWithTag("activity_journal_card").assertIsDisplayed()
    }

    @Test
    fun activityScreen_journalCardShowsPreviewAndOpensJournal() {
        var openJournalCalls = 0
        val today = DateUtils.todayKey()
        val entries = listOf(
            JournalEntryEntity(today, "Warm sunlight", "Evening walk", "2026-12-28T10:00:00.000Z", mood = "calm")
        )

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                WeeklyActivityScreen(
                    state = HomeUiState(
                        preferences = AppPreferences(journalEnabled = true),
                        journalEntries = entries,
                        isLoaded = true
                    ),
                    onOpenJournal = { openJournalCalls++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("activity_list")
            .performScrollToNode(hasTestTag("activity_journal_card"))
        composeTestRule.onNodeWithTag("activity_journal_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_journal_preview", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_journal_streak_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_open_journal_button").performClick()

        assertEquals(1, openJournalCalls)
    }

    @Test
    fun journalScreen_allTimeGalaxyOnlyAndClearsFloatingNavBar() {
        var savedTriple: Triple<String, String, String>? = null
        var savedMood: String? = null
        val today = DateUtils.todayKey()
        val entriesState = androidx.compose.runtime.mutableStateOf<List<JournalEntryEntity>>(emptyList())

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    JournalScreen(
                        state = HomeUiState(
                            journalEntries = entriesState.value,
                            isLoaded = true
                        ),
                        showBackButton = false,
                        onBack = {},
                        onSaveEntry = { d, o, t ->
                            savedTriple = Triple(d, o, t)
                            entriesState.value = listOf(
                                JournalEntryEntity(d, o, t, "2026-12-28T10:00:00.000Z")
                            )
                        },
                        onSaveEntryWithMood = { d, o, t, m ->
                            savedTriple = Triple(d, o, t)
                            savedMood = m
                            entriesState.value = listOf(
                                JournalEntryEntity(d, o, t, "2026-12-28T10:00:00.000Z", mood = m)
                            )
                        },
                        onDeleteEntry = { d ->
                            entriesState.value = entriesState.value.filterNot { it.dateKey == d }
                        }
                    )
                    FrostedDock(
                        activeTab = DockDestination.JOURNAL,
                        onSelectTab = {},
                        onQuickAdd = {},
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Only the all-time galaxy is shown; no monthly toggle, month arrows, or redundant back arrow
        composeTestRule.onNodeWithTag("journal_word_art_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_month_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_sky_mode_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_sky_mode_month").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_prev_month").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_next_month").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_back_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("floating_nav_bar").assertIsDisplayed()

        // Translucent composer overlay sits over the galaxy and clears the nav bar
        composeTestRule.onNodeWithTag("journal_entry_editor").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_mood_cozy").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("journal_item_one_input").performTextReplacement("Fresh snow")
        composeTestRule.onNodeWithTag("journal_item_two_input").performTextReplacement("Family dinner")
        composeTestRule.onNodeWithTag("journal_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(Triple(today, "Fresh snow", "Family dinner"), savedTriple)
        assertEquals("cozy", savedMood)

        // Saving fades the translucent composer away so the full-screen galaxy shines clearly
        composeTestRule.onNodeWithTag("journal_entry_editor").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_compact_saved_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_streak_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_layer_stage_label").assertIsDisplayed()

        // Bottom floating Edit/Write button sits cleanly above the floating nav bar
        val writeButtonBounds = composeTestRule.onNodeWithTag("journal_write_edit_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val dockBounds = composeTestRule.onNodeWithTag("floating_nav_bar")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Expected Journal Edit button bottom (${writeButtonBounds.bottom}) to sit above nav bar top (${dockBounds.top})",
            writeButtonBounds.bottom <= dockBounds.top
        )

        // Entries drawer opens all memories without month arrows; tapping an entry fades the composer back in
        composeTestRule.onNodeWithTag("journal_entries_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("journal_entries_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_sheet_prev_month").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_sheet_next_month").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_history_item_$today").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("journal_entries_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("journal_entry_editor").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_cancel_edit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("journal_entry_editor").assertDoesNotExist()
    }

    @Test
    fun homeScreen_displaySheetShowsOnlyListAndBoardAndSwitchesViews() {
        var currentPrefs by mutableStateOf(AppPreferences())
        val today = DateUtils.todayKey()
        val tasks = listOf(
            TaskWithSubTasks(
                TaskEntity("bt1", "c1", "Prepare deck", priority = Priority.RED.dbValue, dueDate = today, sortOrder = 0.0, createdAt = "2026-12-20T00:00:00.000Z")
            ),
            TaskWithSubTasks(
                TaskEntity("bt2", "c2", "Evening walk", priority = Priority.GREEN.dbValue, dueDate = null, sortOrder = 0.0, createdAt = "2026-12-20T00:00:00.000Z")
            )
        )

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        activeTasks = tasks,
                        preferences = currentPrefs,
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> },
                    onSetTaskViewLayout = { currentPrefs = currentPrefs.copy(taskViewLayout = it) },
                    onSetTaskGrouping = { currentPrefs = currentPrefs.copy(taskGrouping = it) },
                    onSetTaskSortOrder = { currentPrefs = currentPrefs.copy(taskSortOrder = it) },
                    onSetTaskDueFilter = { currentPrefs = currentPrefs.copy(taskDueFilter = it) },
                    onResetDisplaySettings = {
                        currentPrefs = currentPrefs.copy(
                            taskViewLayout = TaskViewLayout.BOARD,
                            taskGrouping = TaskGrouping.CATEGORY,
                            taskSortOrder = TaskSortOrder.MANUAL,
                            taskDueFilter = TaskDueFilter.ALL
                        )
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default is Board view
        composeTestRule.onNodeWithTag("board_view_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_display_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Display sheet contains only Board and List layout preview cards
        composeTestRule.onNodeWithTag("display_sheet_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("display_layout_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("display_layout_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("display_layout_calendar").assertDoesNotExist()

        // Switch to List
        composeTestRule.onNodeWithTag("display_layout_list").performClick()
        composeTestRule.waitForIdle()
        assertEquals(TaskViewLayout.LIST, currentPrefs.taskViewLayout)

        // Reset defaults returns to Board
        composeTestRule.onNodeWithTag("display_reset_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(TaskViewLayout.BOARD, currentPrefs.taskViewLayout)
    }

    @Test
    fun homeScreen_boardViewMoveMenuUpdatesCategoryPriorityAndDueDate() {
        val today = DateUtils.todayKey()
        var currentPrefs by mutableStateOf(
            AppPreferences(
                taskViewLayout = TaskViewLayout.BOARD,
                taskGrouping = TaskGrouping.CATEGORY,
                journalEnabled = true
            )
        )
        var movedCat: Pair<String, String?>? = null
        var updatedPriority: Pair<String, Priority>? = null
        var updatedDueDate: Pair<String, String?>? = null
        val tasks = listOf(
            TaskWithSubTasks(
                TaskEntity("bt1", "c1", "Prepare deck", priority = Priority.RED.dbValue, dueDate = today, sortOrder = 0.0, createdAt = "2026-12-20T00:00:00.000Z")
            )
        )

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = sampleCategories,
                        activeTasks = tasks,
                        preferences = currentPrefs,
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { destCatId, ordered ->
                        movedCat = ordered.first().id to destCatId
                    },
                    onMoveTaskToCategory = { task, destCatId, _ ->
                        movedCat = task.id to destCatId
                    },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> },
                    onUpdateTaskPriority = { task, prio -> updatedPriority = task.id to prio },
                    onUpdateTaskDueDate = { task, due -> updatedDueDate = task.id to due }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Journal lives in the nav bar now, not above Board columns
        composeTestRule.onNodeWithTag("home_journal_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("board_view_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_column_cat_c1").assertIsDisplayed()

        // Slim centered "New board" control appears in Category Board mode and opens create dialog
        composeTestRule.onNodeWithTag("board_add_category_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("New board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_add_category_card").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_name_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_column_cat_c1").performScrollTo().assertIsDisplayed()

        // Move bt1 from c1 to c2 via overflow menu
        composeTestRule.onNodeWithTag("board_card_menu_bt1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_move_action_bt1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_target_cat_c2").performClick()
        composeTestRule.waitForIdle()
        assertEquals("bt1" to "c2", movedCat)

        // Change bt1 priority directly via overflow menu Change priority picker
        composeTestRule.onNodeWithTag("board_card_menu_bt1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_priority_action_bt1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("priority_option_amber").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("bt1" to Priority.AMBER, updatedPriority)

        // Switch grouping to Priority and move bt1 to Low
        composeTestRule.runOnIdle {
            currentPrefs = currentPrefs.copy(taskGrouping = TaskGrouping.PRIORITY)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_card_menu_bt1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_move_action_bt1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_target_prio_green").performClick()
        composeTestRule.waitForIdle()
        assertEquals("bt1" to Priority.GREEN, updatedPriority)

        // Switch grouping to Due date and move bt1 to No date
        composeTestRule.runOnIdle {
            currentPrefs = currentPrefs.copy(taskGrouping = TaskGrouping.DUE_DATE)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_column_due_today").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_card_menu_bt1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_move_action_bt1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_target_due_none").performClick()
        composeTestRule.waitForIdle()
        assertEquals("bt1" to null, updatedDueDate)
    }

    @Test
    fun homeScreen_boardViewReordersCategoriesViaColumnMenu() {
        var movedStep: Pair<String, Int>? = null
        var reorderedIds: List<String>? = null
        var renamedTo: Pair<String, String>? = null
        val now = "2026-12-20T00:00:00.000Z"
        val cats = listOf(
            CategoryEntity("c1", "Work", 0.0, now),
            CategoryEntity("c2", "Personal", 1.0, now)
        )

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(
                        categories = cats,
                        activeTasks = emptyList(),
                        preferences = AppPreferences(
                            taskViewLayout = TaskViewLayout.BOARD,
                            taskGrouping = TaskGrouping.CATEGORY
                        ),
                        isLoaded = true
                    ),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = { reorderedIds = it.map { c -> c.id } },
                    onMoveCategoryUpDown = { _, catId, delta -> movedStep = catId to delta },
                    onRenameCategory = { cat, newName -> renamedTo = cat.id to newName }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Three-dots column menu is removed in board view; press and hold opens the reorder sheet
        composeTestRule.onNodeWithTag("board_col_menu_cat_c1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("board_col_header_cat_c1")
            .assertIsDisplayed()
            .performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("reorder_categories_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reorder_cat_row_c1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reorder_cat_handle_c1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reorder_cat_edit_c1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reorder_cat_row_c2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reorder_cat_handle_c2").assertIsDisplayed()

        // Editing a category name directly inside the reorder sheet opens the edit dialog
        composeTestRule.onNodeWithTag("reorder_cat_edit_c1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_name_input").performTextReplacement("Deep Work")
        composeTestRule.onNodeWithTag("category_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("c1" to "Deep Work", renamedTo)
        composeTestRule.onNodeWithTag("reorder_categories_sheet").assertIsDisplayed()

        // Tapping the circular arrow jumps to that category and closes the sheet
        composeTestRule.onNodeWithTag("reorder_cat_jump_c2").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reorder_categories_sheet").assertDoesNotExist()
        assertEquals(null, movedStep)
        assertEquals(null, reorderedIds)
    }

    @Test
    fun dateUtils_monthlyAnchorPreservesEndOfMonthAndHonorsEndDate() {
        val jan31 = DateUtils.nextOccurrenceDateKey(
            baseDateKey = "2026-12-31",
            rule = RecurrenceRule.MONTHLY,
            anchorDayOfMonth = 31
        )
        assertEquals("2027-01-31", jan31)

        val feb28 = DateUtils.nextOccurrenceDateKey(
            baseDateKey = jan31,
            rule = RecurrenceRule.MONTHLY,
            anchorDayOfMonth = 31
        )
        assertEquals("2027-02-28", feb28)

        val mar31 = DateUtils.nextOccurrenceDateKey(
            baseDateKey = feb28,
            rule = RecurrenceRule.MONTHLY,
            anchorDayOfMonth = 31
        )
        assertEquals("2027-03-31", mar31)

        // Leap year 2028 clamps to Feb 29 and snaps back to Mar 31
        val feb29 = DateUtils.nextOccurrenceDateKey(
            baseDateKey = "2028-01-31",
            rule = RecurrenceRule.MONTHLY,
            anchorDayOfMonth = 31
        )
        assertEquals("2028-02-29", feb29)
        assertEquals(
            "2028-03-31",
            DateUtils.nextOccurrenceDateKey(
                baseDateKey = feb29,
                rule = RecurrenceRule.MONTHLY,
                anchorDayOfMonth = 31
            )
        )

        // End date cuts off occurrences after 2027-02-28
        val projected = DateUtils.projectFutureOccurrences(
            baseDateKey = "2026-12-31",
            rule = RecurrenceRule.MONTHLY,
            fromDateKey = "2027-01-01",
            toDateKey = "2027-05-31",
            anchorDayOfMonth = 31,
            endDateKey = "2027-02-28",
            referenceToday = "2026-12-29"
        )
        assertEquals(listOf("2027-01-31", "2027-02-28"), projected)
    }

    @Test
    fun calendarScreen_showsProjectedMonthlyOccurrenceOnJan31AndOpensParent() {
        var openedTaskId: String? = null
        val recurringTask = TaskEntity(
            id = "rec_rent",
            categoryId = null,
            title = "Pay rent",
            dueDate = "2026-12-31",
            recurrence = RecurrenceRule.MONTHLY.dbValue,
            recurrenceAnchorDay = 31,
            createdAt = "2026-12-01T00:00:00.000Z"
        )

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                CalendarScreen(
                    state = HomeUiState(
                        activeTasks = listOf(TaskWithSubTasks(recurringTask)),
                        isLoaded = true
                    ),
                    selectedDateKey = "2027-01-31",
                    onSelectDate = {},
                    onBack = {},
                    onTaskClick = { openedTaskId = it },
                    onTaskCompleteToggle = {},
                    onAddTaskForDate = {},
                    onCommitTaskOrder = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calendar_ribbon_2027-01-31", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("calendar_group_header_2027-01-31").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_projected_task_rec_rent_2027-01-31")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals("rec_rent", openedTaskId)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
    fun homeScreen_compactWidthShowsAllPriorityFiltersWithoutScrolling() {
        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(categories = sampleCategories, activeTasks = sampleTasks, isLoaded = true),
                    onSearchChange = {},
                    onFilterChange = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onCreateCategory = {},
                    onOpenQuickAdd = {},
                    onOpenReminders = {},
                    onToggleDarkMode = {},
                    onCommitTaskOrder = { _, _ -> },
                    onMoveTaskToCategory = { _, _, _ -> },
                    onMoveTaskUpDown = { _, _, _, _ -> },
                    onReorderCategories = {},
                    onMoveCategoryUpDown = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        val allRight = composeTestRule.onNodeWithTag("filter_all").assertIsDisplayed().getUnclippedBoundsInRoot().right
        val highBounds = composeTestRule.onNodeWithTag("filter_high").assertIsDisplayed().getUnclippedBoundsInRoot()
        val medBounds = composeTestRule.onNodeWithTag("filter_medium").assertIsDisplayed().getUnclippedBoundsInRoot()
        val lowBounds = composeTestRule.onNodeWithTag("filter_low").assertIsDisplayed().getUnclippedBoundsInRoot()
        val noneBounds = composeTestRule.onNodeWithTag("filter_none").assertIsDisplayed().getUnclippedBoundsInRoot()
        val displayLeft = composeTestRule.onNodeWithTag("home_display_button").assertIsDisplayed().getUnclippedBoundsInRoot().left

        assertTrue("Expected All before High", allRight <= highBounds.left)
        assertTrue("Expected High before Med", highBounds.right <= medBounds.left)
        assertTrue("Expected Med before Low", medBounds.right <= lowBounds.left)
        assertTrue("Expected Low before None", lowBounds.right <= noneBounds.left)
        assertTrue("Expected None before Display button", noneBounds.right <= displayLeft)
    }

    @Test
    fun calendarScreen_dayHourlyGridAllowsTappingOpenHourSlot() {
        var tappedDate: String? = null
        var tappedTime: String? = null
        var tappedDuration: Int? = null

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                CalendarScreen(
                    state = HomeUiState(categories = sampleCategories, activeTasks = sampleTasks, isLoaded = true),
                    selectedDateKey = "2026-12-22",
                    onSelectDate = {},
                    onBack = {},
                    onTaskClick = {},
                    onTaskCompleteToggle = {},
                    onAddTaskForDate = {},
                    onCommitTaskOrder = { _, _ -> },
                    onAddTaskInSlot = { dateKey, timeKey, duration ->
                        tappedDate = dateKey
                        tappedTime = timeKey
                        tappedDuration = duration
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calendar_mode_day").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("day_schedule_timeline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("timeline_hour_slot_9").performScrollTo().assertIsDisplayed().performClick()
        assertEquals("2026-12-22", tappedDate)
        assertEquals("09:00", tappedTime)
        assertEquals(30, tappedDuration)
    }

    @Test
    fun quickAddSheet_parsesNaturalLanguageAndSupportsAmPmFlip() {
        var savedTitle: String? = null
        var savedTime: String? = null
        var savedDuration: Int? = null

        composeTestRule.setContent {
            SixtyTheme(darkTheme = false) {
                QuickAddSheet(
                    categories = sampleCategories,
                    preferences = AppPreferences(),
                    preselectedCategoryId = null,
                    preselectedDateKey = null,
                    onDismiss = {},
                    onCreateCategoryInline = { _, _ -> },
                    onCreateTask = { title, _, _, _, _, dueTime, _, _, _, _, duration ->
                        savedTitle = title
                        savedTime = dueTime
                        savedDuration = duration
                    },
                    onRequestNotificationPermission = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_add_title_input").performTextInput("Gym tomorrow at 7 for 45m")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_add_nl_chip").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_add_chip_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_flip_ampm").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_add_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Gym", savedTitle)
        assertEquals("19:00", savedTime)
        assertEquals(45, savedDuration)
    }
}
