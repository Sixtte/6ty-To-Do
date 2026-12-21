package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class Priority(val dbValue: String, val label: String, val a11yLabel: String, val sortRank: Int) {
    RED("red", "High", "High priority", 0),
    AMBER("amber", "Medium", "Medium priority", 1),
    GREEN("green", "Low", "Low priority", 2);

    companion object {
        fun fromDb(value: String?): Priority = when (value?.lowercase()) {
            "red", "high" -> RED
            "green", "low" -> GREEN
            else -> AMBER
        }
    }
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
    @ColumnInfo(name = "created_at") val createdAt: String
)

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
    val priority: String = Priority.AMBER.dbValue,
    @ColumnInfo(name = "due_date") val dueDate: String? = null, // YYYY-MM-DD
    @ColumnInfo(name = "due_time") val dueTime: String? = null, // HH:mm
    @ColumnInfo(name = "reminder_offset_mins") val reminderOffsetMins: Int? = null,
    @ColumnInfo(name = "notification_id") val notificationId: Int? = null,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Double = 0.0,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "completed_at") val completedAt: String? = null
) {
    val priorityEnum: Priority get() = Priority.fromDb(priority)
}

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

data class AppPreferences(
    val defaultPriority: Priority = Priority.AMBER,
    val lastUsedCategoryId: String? = null,
    val defaultReminderOffsetMins: Int? = null,
    val onboardingSeen: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val swipeLeftAction: SwipeAction = SwipeAction.DELETE,
    val swipeRightAction: SwipeAction = SwipeAction.MANAGE
)

data class BackupPayload(
    val version: Int = 1,
    val exportedAt: String,
    val categories: List<CategoryEntity>,
    val tasks: List<TaskEntity>,
    val subtasks: List<SubTaskEntity>,
    val preferences: AppPreferences
)
