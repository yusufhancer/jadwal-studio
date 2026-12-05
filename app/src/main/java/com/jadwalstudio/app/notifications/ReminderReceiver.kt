package com.jadwalstudio.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jadwalstudio.app.data.StudioRepository
import kotlinx.coroutines.runBlocking

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                ReminderScheduler.reschedulePersistedFromBoot(context)
                val repo = StudioRepository(context.applicationContext)
                if (repo.signedIn) {
                    ReminderScheduler.scheduleBackgroundSync(context.applicationContext)
                }
            }
            ReminderScheduler.ACTION_FIRE_REMINDER -> {
                val wakeLock = ReminderScheduler.acquireShortWakeLock(context)
                try {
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
                } finally {
                    runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                }
            }
            ReminderScheduler.ACTION_POLL_CLASSROOM_SYNC -> {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                val wakeLock = ReminderScheduler.acquireShortWakeLock(appContext, 15_000L)
                Thread {
                    try {
                        val repo = StudioRepository(appContext)
                        if (!repo.signedIn) {
                            ReminderScheduler.cancelBackgroundSync(appContext)
                            return@Thread
                        }
                        val refreshed = runBlocking { repo.refreshQuietly() }
                        if (refreshed) {
                            repo.notifyIncomingAlerts()
                            ReminderScheduler.syncAllFromRepositoryState(appContext, repo)
                        }
                        ReminderScheduler.scheduleBackgroundSync(appContext)
                    } catch (_: Exception) {
                        // Keep periodic sync alive even when temporary network hiccup happens
                        runCatching { ReminderScheduler.scheduleBackgroundSync(appContext) }
                    } finally {
                        runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                        pendingResult.finish()
                    }
                }.start()
            }
        }
    }
}
