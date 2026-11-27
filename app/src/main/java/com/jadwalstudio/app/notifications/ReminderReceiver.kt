package com.jadwalstudio.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                ReminderScheduler.reschedulePersistedFromBoot(context)
            }
            ReminderScheduler.ACTION_FIRE_REMINDER -> {
                val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
                    .ifBlank { "Pengingat JadwalStudio" }
                val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
                val reqCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 8001)
                val category = runCatching {
                    ReminderCategory.valueOf(
                        intent.getStringExtra(ReminderScheduler.EXTRA_CATEGORY) ?: ReminderCategory.TASK.name
                    )
                }.getOrDefault(ReminderCategory.TASK)
                val targetTaskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID)?.takeIf { it.isNotBlank() }
                val openSchedule = intent.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_SCHEDULE, false)
                ReminderScheduler.postReminderNotification(
                    context = context,
                    notificationId = reqCode,
                    title = title,
                    body = body,
                    category = category,
                    targetTaskId = targetTaskId,
                    openScheduleTab = openSchedule
                )
            }
        }
    }
}
