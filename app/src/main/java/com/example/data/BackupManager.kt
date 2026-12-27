package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    fun encode(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("app", "6ty")
            put("version", payload.version)
            put("exported_at", payload.exportedAt)

            put("categories", JSONArray().apply {
                payload.categories.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name)
                        put("sort_order", cat.sortOrder)
                        put("created_at", cat.createdAt)
                        if (cat.colorHex != null) put("color_hex", cat.colorHex) else put("color_hex", JSONObject.NULL)
                        if (cat.iconName != null) put("icon_name", cat.iconName) else put("icon_name", JSONObject.NULL)
                    })
                }
            })

            put("tasks", JSONArray().apply {
                payload.tasks.forEach { task ->
                    put(JSONObject().apply {
                        put("id", task.id)
                        if (task.categoryId != null) put("category_id", task.categoryId) else put("category_id", JSONObject.NULL)
                        put("title", task.title)
                        if (task.description != null) put("description", task.description) else put("description", JSONObject.NULL)
                        put("priority", task.priority)
                        if (task.dueDate != null) put("due_date", task.dueDate) else put("due_date", JSONObject.NULL)
                        if (task.dueTime != null) put("due_time", task.dueTime) else put("due_time", JSONObject.NULL)
                        if (task.reminderOffsetMins != null) put("reminder_offset_mins", task.reminderOffsetMins) else put("reminder_offset_mins", JSONObject.NULL)
                        if (task.notificationId != null) put("notification_id", task.notificationId) else put("notification_id", JSONObject.NULL)
                        put("is_completed", task.isCompleted)
                        put("sort_order", task.sortOrder)
                        put("created_at", task.createdAt)
                        if (task.completedAt != null) put("completed_at", task.completedAt) else put("completed_at", JSONObject.NULL)
                        put("recurrence", task.recurrence)
                    })
                }
            })

            put("subtasks", JSONArray().apply {
                payload.subtasks.forEach { sub ->
                    put(JSONObject().apply {
                        put("id", sub.id)
                        put("task_id", sub.taskId)
                        put("title", sub.title)
                        put("is_completed", sub.isCompleted)
                        put("sort_order", sub.sortOrder)
                    })
                }
            })

            put("app_preferences", JSONObject().apply {
                put("default_priority", payload.preferences.defaultPriority.dbValue)
                if (payload.preferences.lastUsedCategoryId != null) {
                    put("last_used_category_id", payload.preferences.lastUsedCategoryId)
                } else {
                    put("last_used_category_id", JSONObject.NULL)
                }
                if (payload.preferences.defaultReminderOffsetMins != null) {
                    put("default_reminder_offset_mins", payload.preferences.defaultReminderOffsetMins)
                } else {
                    put("default_reminder_offset_mins", JSONObject.NULL)
                }
                put("onboarding_seen", payload.preferences.onboardingSeen)
                put("theme_mode", payload.preferences.themeMode.dbValue)
                put("swipe_left_action", payload.preferences.swipeLeftAction.dbValue)
                put("swipe_right_action", payload.preferences.swipeRightAction.dbValue)
                put("show_priority_badges", payload.preferences.showPriorityBadges)
                put("push_reminders_enabled", payload.preferences.pushRemindersEnabled)
                put("notification_prompt_shown", payload.preferences.notificationPromptShown)
            })
        }
        return root.toString(2)
    }

    fun decode(json: String): BackupPayload {
        val root = JSONObject(json)
        val categories = mutableListOf<CategoryEntity>()
        val catArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArr.length()) {
            val obj = catArr.getJSONObject(i)
            categories.add(
                CategoryEntity(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    sortOrder = obj.optDouble("sort_order", i.toDouble()),
                    createdAt = obj.optString("created_at", DateUtils.nowIsoUtc()),
                    colorHex = obj.optNullableString("color_hex"),
                    iconName = obj.optNullableString("icon_name")
                )
            )
        }

        val tasks = mutableListOf<TaskEntity>()
        val taskArr = root.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until taskArr.length()) {
            val obj = taskArr.getJSONObject(i)
            tasks.add(
                TaskEntity(
                    id = obj.getString("id"),
                    categoryId = obj.optNullableString("category_id"),
                    title = obj.getString("title"),
                    description = obj.optNullableString("description"),
                    priority = Priority.fromDb(obj.optString("priority", "amber")).dbValue,
                    dueDate = obj.optNullableString("due_date"),
                    dueTime = obj.optNullableString("due_time"),
                    reminderOffsetMins = if (obj.isNull("reminder_offset_mins")) null else obj.optInt("reminder_offset_mins"),
                    notificationId = if (obj.isNull("notification_id")) null else obj.optInt("notification_id"),
                    isCompleted = obj.optBoolean("is_completed", false),
                    sortOrder = obj.optDouble("sort_order", i.toDouble()),
                    createdAt = obj.optString("created_at", DateUtils.nowIsoUtc()),
                    completedAt = obj.optNullableString("completed_at"),
                    recurrence = RecurrenceRule.fromDb(obj.optNullableString("recurrence")).dbValue
                )
            )
        }

        val subtasks = mutableListOf<SubTaskEntity>()
        val subArr = root.optJSONArray("subtasks") ?: JSONArray()
        for (i in 0 until subArr.length()) {
            val obj = subArr.getJSONObject(i)
            subtasks.add(
                SubTaskEntity(
                    id = obj.getString("id"),
                    taskId = obj.getString("task_id"),
                    title = obj.getString("title"),
                    isCompleted = obj.optBoolean("is_completed", false),
                    sortOrder = obj.optDouble("sort_order", i.toDouble())
                )
            )
        }

        val prefsObj = root.optJSONObject("app_preferences")
        val prefs = AppPreferences(
            defaultPriority = Priority.fromDb(prefsObj?.optString("default_priority", "none")),
            lastUsedCategoryId = prefsObj?.optNullableString("last_used_category_id"),
            defaultReminderOffsetMins = if (prefsObj == null || prefsObj.isNull("default_reminder_offset_mins")) {
                null
            } else {
                prefsObj.optInt("default_reminder_offset_mins")
            },
            onboardingSeen = prefsObj?.optBoolean("onboarding_seen", false) ?: false,
            themeMode = ThemeMode.fromDb(prefsObj?.optString("theme_mode", "system")),
            swipeLeftAction = SwipeAction.fromDb(
                prefsObj?.optNullableString("swipe_left_action")
                    ?: prefsObj?.optNullableString("task_swipe_left")
                    ?: prefsObj?.optNullableString("category_swipe_left"),
                fallback = SwipeAction.DELETE
            ).takeIf { it != SwipeAction.NONE } ?: SwipeAction.DELETE,
            swipeRightAction = SwipeAction.fromDb(
                prefsObj?.optNullableString("swipe_right_action")
                    ?: prefsObj?.optNullableString("task_swipe_right")
                    ?: prefsObj?.optNullableString("category_swipe_right"),
                fallback = SwipeAction.MANAGE
            ).takeIf { it != SwipeAction.NONE } ?: SwipeAction.MANAGE,
            showPriorityBadges = prefsObj?.optBoolean("show_priority_badges", true) ?: true,
            pushRemindersEnabled = prefsObj?.optBoolean("push_reminders_enabled", false) ?: false,
            notificationPromptShown = prefsObj?.optBoolean("notification_prompt_shown", false) ?: false
        )

        return BackupPayload(
            version = root.optInt("version", 2),
            exportedAt = root.optString("exported_at", DateUtils.nowIsoUtc()),
            categories = categories,
            tasks = tasks,
            subtasks = subtasks,
            preferences = prefs
        )
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
}
