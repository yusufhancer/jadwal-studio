package com.jadwalstudio.app.notifications

enum class ReminderCategory {
    WARNING,
    CLASSROOM,
    TASK,
    SCHEDULE,
    EVENT
}

enum class AlertSeverity {
    OVERDUE,
    URGENT,
    UPCOMING
}

data class ReminderPreferences(
    val taskRemindersEnabled: Boolean = true,
    val scheduleRemindersEnabled: Boolean = true,
    val eventRemindersEnabled: Boolean = true
)

data class TaskWarningAlert(
    val id: String,
    val taskId: String,
    val taskTitle: String,
    val groupName: String,
    val senderName: String,
    val targetUserId: String,
    val message: String,
    val createdAt: String,
    val readAt: String = ""
)

data class PlannedReminder(
    val requestCode: Int,
    val stableKey: String,
    val category: ReminderCategory,
    val triggerAtMillis: Long,
    val title: String,
    val body: String,
    val targetTaskId: String? = null,
    val openScheduleTab: Boolean = false
)

data class InAppReminderAlert(
    val id: String,
    val category: ReminderCategory,
    val severity: AlertSeverity,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val targetTaskId: String? = null,
    val openScheduleTab: Boolean = false,
    val sortOrderMillis: Long
)
