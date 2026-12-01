package com.jadwalstudio.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.jadwalstudio.app.MainActivity
import com.jadwalstudio.app.R
import com.jadwalstudio.app.ui.screens.CalendarEventItem
import com.jadwalstudio.app.ui.screens.ScheduleItem
import com.jadwalstudio.app.ui.screens.SubjectTaskItem
import org.json.JSONArray
import org.json.JSONObject

object ReminderScheduler {
    private const val PREFS_NAME = "jadwalstudio_reminders"
    private const val KEY_PREF_TASK = "pref_task_reminders"
    private const val KEY_PREF_SCHEDULE = "pref_schedule_reminders"
    private const val KEY_PREF_EVENT = "pref_event_reminders"
    private const val KEY_STORED_ALARMS = "stored_alarm_specs"

    const val CHANNEL_TASKS_ID = "jadwalstudio_task_reminders"
    const val CHANNEL_SCHEDULE_ID = "jadwalstudio_schedule_reminders"

    const val ACTION_FIRE_REMINDER = "com.jadwalstudio.app.ACTION_FIRE_REMINDER"
    const val EXTRA_REQUEST_CODE = "reminder_request_code"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_BODY = "reminder_body"
    const val EXTRA_CATEGORY = "reminder_category"
    const val EXTRA_TASK_ID = "reminder_task_id"
    const val EXTRA_OPEN_SCHEDULE = "reminder_open_schedule"

    fun loadPreferences(context: Context): ReminderPreferences {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ReminderPreferences(
            taskRemindersEnabled = prefs.getBoolean(KEY_PREF_TASK, true),
            scheduleRemindersEnabled = prefs.getBoolean(KEY_PREF_SCHEDULE, true),
            eventRemindersEnabled = prefs.getBoolean(KEY_PREF_EVENT, true)
        )
    }

    fun savePreferences(context: Context, preferences: ReminderPreferences) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_PREF_TASK, preferences.taskRemindersEnabled)
            .putBoolean(KEY_PREF_SCHEDULE, preferences.scheduleRemindersEnabled)
            .putBoolean(KEY_PREF_EVENT, preferences.eventRemindersEnabled)
            .apply()
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val taskChannel = NotificationChannel(
            CHANNEL_TASKS_ID,
            "Pengingat Deadline & Event",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi H-3, H-1, dan 1 jam sebelum deadline tugas atau event"
        }
        val scheduleChannel = NotificationChannel(
            CHANNEL_SCHEDULE_ID,
            "Pengingat Jadwal Pelajaran",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi 15 menit sebelum mata pelajaran dimulai"
        }
        nm.createNotificationChannel(taskChannel)
        nm.createNotificationChannel(scheduleChannel)
    }

    fun syncAll(
        context: Context,
        tasks: List<SubjectTaskItem>,
        schedules: List<ScheduleItem>,
        events: List<CalendarEventItem>,
        prefs: ReminderPreferences = loadPreferences(context)
    ) {
        ensureChannels(context)
        val now = System.currentTimeMillis()
        val planned = ReminderPlanner.buildPlannedReminders(tasks, schedules, events, prefs, now)
        cancelPreviouslyScheduled(context)
        persistPlannedAlarms(context, planned)
        planned.forEach { scheduleAlarm(context, it) }
    }

    fun reschedulePersistedFromBoot(context: Context) {
        ensureChannels(context)
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STORED_ALARMS, null).orEmpty()
        if (raw.isBlank()) return
        val now = System.currentTimeMillis()
        val kept = mutableListOf<PlannedReminder>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val triggerAt = obj.optLong("triggerAtMillis", 0L)
                if (triggerAt <= now) continue
                kept += PlannedReminder(
                    requestCode = obj.optInt("requestCode"),
                    stableKey = obj.optString("stableKey"),
                    category = runCatching {
                        ReminderCategory.valueOf(obj.optString("category", "TASK"))
                    }.getOrDefault(ReminderCategory.TASK),
                    triggerAtMillis = triggerAt,
                    title = obj.optString("title"),
                    body = obj.optString("body"),
                    targetTaskId = obj.optString("targetTaskId").takeIf { it.isNotBlank() },
                    openScheduleTab = obj.optBoolean("openScheduleTab", false)
                )
            }
        }
        persistPlannedAlarms(context, kept)
        kept.forEach { scheduleAlarm(context, it) }
    }

    fun postReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        category: ReminderCategory,
        targetTaskId: String?,
        openScheduleTab: Boolean
    ): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        val channelId = if (category == ReminderCategory.SCHEDULE) CHANNEL_SCHEDULE_ID else CHANNEL_TASKS_ID
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (!targetTaskId.isNullOrBlank()) putExtra(EXTRA_TASK_ID, targetTaskId)
            if (openScheduleTab) putExtra(EXTRA_OPEN_SCHEDULE, true)
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val notif = builder
            .setSmallIcon(R.drawable.logo_header)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .build()
        nm.notify(notificationId, notif)
        return true
    }

    fun sendTestNotification(context: Context): Boolean {
        return postReminderNotification(
            context = context,
            notificationId = 9901,
            title = "Pengingat JadwalStudio Aktif",
            body = "Pengingat deadline tugas (kustom/otomatis) dan jadwal kelas siap berjalan.",
            category = ReminderCategory.TASK,
            targetTaskId = null,
            openScheduleTab = false
        )
    }

    fun postWarningNotification(
        context: Context,
        warningId: String,
        taskTitle: String,
        senderName: String,
        message: String,
        taskId: String
    ): Boolean {
        val notifId = 800000 + ((warningId.hashCode() and 0x7fffffff) % 90000)
        return postReminderNotification(
            context = context,
            notificationId = notifId,
            title = "Peringatan Tugas: $taskTitle",
            body = "$senderName: $message",
            category = ReminderCategory.WARNING,
            targetTaskId = taskId,
            openScheduleTab = false
        )
    }

    private fun cancelPreviouslyScheduled(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STORED_ALARMS, null).orEmpty()
        if (raw.isBlank()) return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val code = obj.optInt("requestCode")
                val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE_REMINDER)
                val pi = PendingIntent.getBroadcast(
                    context,
                    code,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }
    }

    private fun persistPlannedAlarms(context: Context, planned: List<PlannedReminder>) {
        val arr = JSONArray()
        planned.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("requestCode", item.requestCode)
                    put("stableKey", item.stableKey)
                    put("category", item.category.name)
                    put("triggerAtMillis", item.triggerAtMillis)
                    put("title", item.title)
                    put("body", item.body)
                    put("targetTaskId", item.targetTaskId.orEmpty())
                    put("openScheduleTab", item.openScheduleTab)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_STORED_ALARMS, arr.toString())
            .apply()
    }

    private fun scheduleAlarm(context: Context, reminder: PlannedReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            putExtra(EXTRA_REQUEST_CODE, reminder.requestCode)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_BODY, reminder.body)
            putExtra(EXTRA_CATEGORY, reminder.category.name)
            putExtra(EXTRA_TASK_ID, reminder.targetTaskId.orEmpty())
            putExtra(EXTRA_OPEN_SCHEDULE, reminder.openScheduleTab)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminder.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        }
    }
}
