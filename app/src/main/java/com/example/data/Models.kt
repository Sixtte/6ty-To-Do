package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class Priority(val dbValue: String, val label: String, val a11yLabel: String, val badgeCode: String, val sortRank: Int) {
    RED("red", "High", "High priority", "H", 0),
    AMBER("amber", "Medium", "Medium priority", "M", 1),
    GREEN("green", "Low", "Low priority", "L", 2),
    NONE("none", "None", "No priority", "", 3);

    companion object {
        fun fromDb(value: String?): Priority = when (value?.lowercase()) {
            "red", "high" -> RED
            "amber", "medium" -> AMBER
            "green", "low" -> GREEN
            "none" -> NONE
            else -> NONE
        }
    }
}

enum class RecurrenceRule(val dbValue: String, val label: String, val shortLabel: String) {
    NONE("none", "Never", ""),
    DAILY("daily", "Daily", "Daily"),
    WEEKDAYS("weekdays", "Weekdays", "Wkdays"),
    WEEKLY("weekly", "Weekly", "Weekly"),
    MONTHLY("monthly", "Monthly", "Monthly");

    companion object {
        fun fromDb(value: String?): RecurrenceRule = when (value?.lowercase()) {
            "daily" -> DAILY
            "weekdays" -> WEEKDAYS
            "weekly" -> WEEKLY
            "monthly" -> MONTHLY
            else -> NONE
        }
    }
}

enum class CategoryIconOption(val dbValue: String, val label: String) {
    FOLDER("folder", "Folder"),
    WORK("work", "Work"),
    HOME("home", "Home"),
    FITNESS("fitness", "Health"),
    SHOPPING("shopping", "Errands"),
    HEART("heart", "Personal"),
    STAR("star", "Focus"),
    BOOK("book", "Study");

    companion object {
        fun fromDb(value: String?): CategoryIconOption =
            entries.firstOrNull { it.dbValue == value?.lowercase() } ?: FOLDER
    }
}

object CategoryTagPalette {
    val hexOptions: List<String> = listOf(
        "#1E6FFF", // Cobalt
        "#1BB89A", // Teal
        "#E05246", // Coral
        "#D99300", // Amber
        "#7C5CFA", // Violet
        "#1F9D55", // Emerald
        "#D9468F", // Rose
        "#5D6B82"  // Slate
    )
}

enum class ReminderOffset(val minutes: Int?, val label: String) {
    NONE(null, "No reminder"),
    AT_TIME(0, "At due time"),
    MIN_15(15, "15 min before"),
    HOUR_1(60, "1 hour before"),
    DAY_1(1440, "1 day before");

    companion object {
        fun fromMinutes(minutes: Int?): ReminderOffset = when (minutes) {
            null -> NONE
            0 -> AT_TIME
            15 -> MIN_15
            60 -> HOUR_1
            1440 -> DAY_1
            else -> NONE
        }

        fun formatCustom(minutes: Int?): String {
            if (minutes == null) return "No reminder"
            if (minutes == 0) return "At due time"
            if (minutes < 60) return "$minutes min before"
            if (minutes == 60) return "1 hour before"
            if (minutes % 60 == 0 && minutes < 1440) return "${minutes / 60} hours before"
            if (minutes == 1440) return "1 day before"
            val hours = minutes / 60
            val mins = minutes % 60
            return if (hours > 0) "${hours}h ${mins}m before" else "${mins}m before"
        }
    }
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Double,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "color_hex") val colorHex: String? = null,
    @ColumnInfo(name = "icon_name") val iconName: String? = null
) {
    val iconOption: CategoryIconOption get() = CategoryIconOption.fromDb(iconName)
}

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["category_id"]),
        Index(value = ["due_date"]),
        Index(value = ["is_completed"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String?,
    val title: String,
    val description: String? = null,
    val priority: String = Priority.NONE.dbValue,
    @ColumnInfo(name = "due_date") val dueDate: String? = null, // YYYY-MM-DD
    @ColumnInfo(name = "due_time") val dueTime: String? = null, // HH:mm
    @ColumnInfo(name = "reminder_offset_mins") val reminderOffsetMins: Int? = null,
    @ColumnInfo(name = "notification_id") val notificationId: Int? = null,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Double = 0.0,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "completed_at") val completedAt: String? = null,
    @ColumnInfo(name = "recurrence") val recurrence: String = RecurrenceRule.NONE.dbValue,
    @ColumnInfo(name = "recurrence_end_date") val recurrenceEndDate: String? = null,
    @ColumnInfo(name = "recurrence_anchor_day") val recurrenceAnchorDay: Int? = null,
    @ColumnInfo(name = "google_calendar_event_id") val googleCalendarEventId: String? = null,
    @ColumnInfo(name = "gcal_sync_state") val gcalSyncState: String = GCalSyncState.NONE.dbValue,
    @ColumnInfo(name = "duration_minutes") val durationMinutes: Int = 30,
    @ColumnInfo(name = "preferred_window") val preferredWindow: String? = null,
    @ColumnInfo(name = "parsed_time_dismissed") val parsedTimeDismissed: Boolean = false
) {
    val priorityEnum: Priority get() = Priority.fromDb(priority)
    val recurrenceEnum: RecurrenceRule get() = RecurrenceRule.fromDb(recurrence)
    val gcalSyncStateEnum: GCalSyncState get() = GCalSyncState.fromDb(gcalSyncState)
    val preferredWindowEnum: PreferredWindow get() = PreferredWindow.fromDb(preferredWindow)
    val safeDurationMinutes: Int get() = durationMinutes.coerceIn(5, 720)
}

enum class PreferredWindow(val dbValue: String, val label: String, val startMinute: Int, val endMinute: Int) {
    ANY("any", "Any time", 7 * 60, 22 * 60),
    MORNING("morning", "Morning", 7 * 60, 12 * 60),
    AFTERNOON("afternoon", "Afternoon", 12 * 60, 17 * 60),
    EVENING("evening", "Evening", 17 * 60, 22 * 60);

    companion object {
        fun fromDb(value: String?): PreferredWindow = when (value?.lowercase()) {
            "morning" -> MORNING
            "afternoon" -> AFTERNOON
            "evening" -> EVENING
            else -> ANY
        }
    }
}

@Entity(
    tableName = "external_calendar_events",
    indices = [Index(value = ["date_key"])]
)
data class ExternalCalendarEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String? = null,
    @ColumnInfo(name = "date_key") val dateKey: String,
    @ColumnInfo(name = "start_time") val startTime: String? = null,
    @ColumnInfo(name = "end_time") val endTime: String? = null,
    @ColumnInfo(name = "is_all_day") val isAllDay: Boolean = false,
    @ColumnInfo(name = "html_link") val htmlLink: String? = null,
    @ColumnInfo(name = "calendar_email") val calendarEmail: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

enum class GCalSyncState(val dbValue: String) {
    NONE("none"),
    PENDING_UPSERT("pending_upsert"),
    PENDING_DELETE("pending_delete"),
    SYNCED("synced");

    companion object {
        fun fromDb(value: String?): GCalSyncState = when (value?.lowercase()) {
            "pending_upsert" -> PENDING_UPSERT
            "pending_delete" -> PENDING_DELETE
            "synced" -> SYNCED
            else -> NONE
        }
    }
}

@Entity(tableName = "gcal_pending_deletions")
data class PendingCalendarDeletionEntity(
    @PrimaryKey @ColumnInfo(name = "event_id") val eventId: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["task_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["task_id"])]
)
data class SubTaskEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "task_id") val taskId: String,
    val title: String,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Double = 0.0
)

data class TaskWithSubTasks(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "task_id"
    )
    val subTasks: List<SubTaskEntity> = emptyList()
) {
    val orderedSubTasks: List<SubTaskEntity>
        get() = subTasks.sortedBy { it.sortOrder }
}

enum class ThemeMode(val dbValue: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "System");

    companion object {
        fun fromDb(value: String?): ThemeMode = when (value?.lowercase()) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

enum class SwipeAction(val dbValue: String, val label: String) {
    NONE("none", "None"),
    COMPLETE("complete", "Complete"),
    MANAGE("manage", "Manage"),
    MOVE("move", "Move"),
    DELETE("delete", "Delete");

    companion object {
        fun fromDb(value: String?, fallback: SwipeAction = NONE): SwipeAction =
            when (value?.lowercase()) {
                "none" -> NONE
                "complete" -> COMPLETE
                "delete" -> DELETE
                "manage", "rename", "add_task", "cycle_priority" -> MANAGE
                "move", "move_category" -> MOVE
                else -> fallback
            }
    }
}

enum class JournalMood(val dbValue: String, val label: String, val accentHex: Long) {
    CALM("calm", "Calm", 0xFF4F8DA3),
    JOYFUL("joyful", "Joyful", 0xFFE08E26),
    COZY("cozy", "Cozy", 0xFFC96B52),
    GRATEFUL("grateful", "Grateful", 0xFFD9538A),
    INSPIRED("inspired", "Inspired", 0xFF7A56E0),
    HOPEFUL("hopeful", "Hopeful", 0xFF40946E);

    companion object {
        fun fromDb(value: String?): JournalMood? =
            entries.firstOrNull { it.dbValue == value?.lowercase() }
    }
}

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey @ColumnInfo(name = "date_key") val dateKey: String, // YYYY-MM-DD
    @ColumnInfo(name = "item_one") val itemOne: String,
    @ColumnInfo(name = "item_two") val itemTwo: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
    @ColumnInfo(name = "mood") val mood: String? = null
) {
    val moodEnum: JournalMood? get() = JournalMood.fromDb(mood)
}

enum class TaskViewLayout(val dbValue: String, val label: String) {
    LIST("list", "List"),
    BOARD("board", "Board");

    companion object {
        fun fromDb(value: String?): TaskViewLayout = when (value?.lowercase()) {
            "list" -> LIST
            else -> BOARD
        }
    }
}

enum class TaskGrouping(val dbValue: String, val label: String) {
    CATEGORY("category", "Category"),
    PRIORITY("priority", "Priority"),
    DUE_DATE("due_date", "Due date");

    companion object {
        fun fromDb(value: String?): TaskGrouping = when (value?.lowercase()) {
            "priority" -> PRIORITY
            "due_date" -> DUE_DATE
            else -> CATEGORY
        }
    }
}

enum class TaskSortOrder(val dbValue: String, val label: String) {
    MANUAL("manual", "Manual order"),
    SMART("smart", "Smart"),
    DUE_DATE("due_date", "Due date"),
    PRIORITY("priority", "Priority");

    companion object {
        fun fromDb(value: String?): TaskSortOrder = when (value?.lowercase()) {
            "smart" -> SMART
            "due_date" -> DUE_DATE
            "priority" -> PRIORITY
            else -> MANUAL
        }
    }
}

enum class TaskDueFilter(val dbValue: String, val label: String) {
    ALL("all", "All tasks"),
    OVERDUE("overdue", "Overdue"),
    TODAY("today", "Today"),
    NEXT_7_DAYS("next_7_days", "Next 7 days"),
    NO_DATE("no_date", "No date");

    companion object {
        fun fromDb(value: String?): TaskDueFilter = when (value?.lowercase()) {
            "overdue" -> OVERDUE
            "today" -> TODAY
            "next_7_days" -> NEXT_7_DAYS
            "no_date" -> NO_DATE
            else -> ALL
        }
    }
}

data class AppPreferences(
    val defaultPriority: Priority = Priority.NONE,
    val lastUsedCategoryId: String? = null,
    val defaultReminderOffsetMins: Int? = null,
    val onboardingSeen: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val swipeLeftAction: SwipeAction = SwipeAction.DELETE,
    val swipeRightAction: SwipeAction = SwipeAction.MANAGE,
    val showPriorityBadges: Boolean = true,
    val pushRemindersEnabled: Boolean = false,
    val notificationPromptShown: Boolean = false,
    val journalEnabled: Boolean = true,
    val journalPromptShown: Boolean = true,
    val journalReminderEnabled: Boolean = false,
    val journalReminderTime: String = "20:00",
    val taskViewLayout: TaskViewLayout = TaskViewLayout.BOARD,
    val taskGrouping: TaskGrouping = TaskGrouping.CATEGORY,
    val taskSortOrder: TaskSortOrder = TaskSortOrder.MANUAL,
    val taskDueFilter: TaskDueFilter = TaskDueFilter.ALL,
    val gcalSyncEnabled: Boolean = false,
    val gcalAccountEmail: String? = null,
    val gcalLastSyncedAt: String? = null
) {
    val isGCalConnected: Boolean get() = !gcalAccountEmail.isNullOrBlank()

    val hasCustomDisplaySettings: Boolean
        get() = taskViewLayout != TaskViewLayout.BOARD ||
            taskGrouping != TaskGrouping.CATEGORY ||
            taskSortOrder != TaskSortOrder.MANUAL ||
            taskDueFilter != TaskDueFilter.ALL
}

data class BackupPayload(
    val version: Int = 7,
    val exportedAt: String,
    val categories: List<CategoryEntity>,
    val tasks: List<TaskEntity>,
    val subtasks: List<SubTaskEntity>,
    val preferences: AppPreferences,
    val journalEntries: List<JournalEntryEntity> = emptyList()
)
