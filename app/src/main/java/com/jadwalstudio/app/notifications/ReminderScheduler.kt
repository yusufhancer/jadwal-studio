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
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.jadwalstudio.app.MainActivity
import com.jadwalstudio.app.R
import com.jadwalstudio.app.data.StudioRepository
import com.jadwalstudio.app.ui.screens.CalendarEventItem
import com.jadwalstudio.app.ui.screens.ScheduleItem
import com.jadwalstudio.app.ui.screens.SubjectTaskItem
import com.jadwalstudio.app.utils.TaskDateUtils
import com.jadwalstudio.app.utils.TaskProgressUtils
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object ReminderScheduler {
    private const val PREFS_NAME = "jadwalstudio_reminders"
    private const val KEY_PREF_TASK = "pref_task_reminders"
    private const val KEY_PREF_SCHEDULE = "pref_schedule_reminders"
    private const val KEY_PREF_EVENT = "pref_event_reminders"
    private const val KEY_STORED_ALARMS = "stored_alarm_specs"

    const val CHANNEL_TASKS_ID = "jadwalstudio_task_reminders_v3"
    const val CHANNEL_SCHEDULE_ID = "jadwalstudio_schedule_reminders_v3"
    const val CHANNEL_CLASSROOM_ID = "jadwalstudio_classroom_alerts_v3"
    const val CHANNEL_UPDATES_ID = "jadwalstudio_updates_v3"

    const val ACTION_FIRE_REMINDER = "com.jadwalstudio.app.ACTION_FIRE_REMINDER"
    const val ACTION_POLL_CLASSROOM_SYNC = "com.jadwalstudio.app.ACTION_POLL_CLASSROOM_SYNC"

    const val EXTRA_REQUEST_CODE = "reminder_request_code"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_BODY = "reminder_body"
    const val EXTRA_CATEGORY = "reminder_category"
    const val EXTRA_TASK_ID = "reminder_task_id"
    const val EXTRA_OPEN_SCHEDULE = "reminder_open_schedule"

    private const val REQUEST_CODE_BACKGROUND_SYNC = 950_001
    private const val BACKGROUND_SYNC_INTERVAL_MS = 10_000L

    /** Multi-burst long vibration pattern (~3.5s) so alerts remain unmistakable. */
    val BRUTAL_VIBRATION_PATTERN = longArrayOf(0L, 650L, 120L, 650L, 120L, 850L, 120L, 950L)
    private val BRUTAL_VIBRATION_AMPLITUDES = intArrayOf(0, 255, 0, 255, 0, 255, 0, 255)
    private val TS_REGEX = Regex("""^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})(?:\.\d+)?(Z|[+-]\d{2}(?::?\d{2})?)?$""")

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

        // Remove legacy channel IDs so upgraded devices pick up alarm-priority brutal vibration immediately.
        listOf(
            "jadwalstudio_task_reminders",
            "jadwalstudio_schedule_reminders",
            "jadwalstudio_updates",
            "jadwalstudio_task_reminders_v2",
            "jadwalstudio_schedule_reminders_v2",
            "jadwalstudio_classroom_alerts_v2",
            "jadwalstudio_updates_v2"
        ).forEach { oldId ->
            runCatching { nm.deleteNotificationChannel(oldId) }
        }

        val soundAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        fun createBrutalChannel(id: String, name: String, desc: String): NotificationChannel {
            return NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                description = desc
                enableVibration(true)
                vibrationPattern = BRUTAL_VIBRATION_PATTERN
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(Settings.System.DEFAULT_NOTIFICATION_URI, soundAttr)
            }
        }

        nm.createNotificationChannel(
            createBrutalChannel(
                CHANNEL_TASKS_ID,
                "Pengingat Deadline & Event",
                "Notifikasi H-3, H-1, 1 jam, dan pengingat kustom sebelum deadline tugas atau event"
            )
        )
        nm.createNotificationChannel(
            createBrutalChannel(
                CHANNEL_SCHEDULE_ID,
                "Pengingat Jadwal Pelajaran",
                "Notifikasi 15 menit sebelum mata pelajaran dimulai"
            )
        )
        nm.createNotificationChannel(
            createBrutalChannel(
                CHANNEL_CLASSROOM_ID,
                "Tugas Baru Kelas & Peringatan",
                "Notifikasi langsung saat guru menambahkan tugas kelas atau ada peringatan anggota"
            )
        )
        nm.createNotificationChannel(
            createBrutalChannel(
                CHANNEL_UPDATES_ID,
                "Pembaruan Aplikasi",
                "Notifikasi saat versi baru JadwalStudio tersedia"
            )
        )
    }

    /** Checks whether Android allows the app to run background sync without battery throttling. */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    /** Prompts the OS dialog allowing unrestricted background execution (helpful on OPPO/Realme/Xiaomi). */
    fun openBatteryOptimizationPrompt(context: Context) {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching { context.startActivity(requestIntent); true }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.onFailure {
                openAppInfoSettings(context)
            }
        }
    }

    /** Opens App Details Settings so users on OEM skins can enable Auto-launch / Allow background activity. */
    fun openAppInfoSettings(context: Context) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    /** Briefly keeps CPU awake during off-screen alarm/vibration delivery. */
    fun acquireShortWakeLock(context: Context, durationMs: Long = 5_000L): PowerManager.WakeLock? {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return@runCatching null
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "jadwalstudio:alert_wake").apply {
                setReferenceCounted(false)
                acquire(durationMs)
            }
        }.getOrNull()
    }

    /** Triggers a strong tactile alarm-usage vibration pattern so alerts buzz even outside the app. */
    fun vibrateBrutally(context: Context) {
        acquireShortWakeLock(context, 4_500L)
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(BRUTAL_VIBRATION_PATTERN, BRUTAL_VIBRATION_AMPLITUDES, -1)
                } else {
                    VibrationEffect.createWaveform(BRUTAL_VIBRATION_PATTERN, -1)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect, attrs)
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(BRUTAL_VIBRATION_PATTERN, -1)
            }
        }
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

    /** Rebuilds planned deadline/schedule/event alarms straight from repository JSON state (safe from receivers). */
    fun syncAllFromRepositoryState(context: Context, repository: StudioRepository) {
        val state = repository.state
        val isTeacher = state.optJSONObject("user")?.optString("role").equals("teacher", ignoreCase = true)
        val groups = mutableMapOf<String, String>()
        val groupArr = state.optJSONArray("groups") ?: JSONArray()
        for (i in 0 until groupArr.length()) {
            val g = groupArr.optJSONObject(i) ?: continue
            groups[g.optString("id")] = g.optString("name")
        }

        val tasks = mutableListOf<SubjectTaskItem>()
        val taskArr = state.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until taskArr.length()) {
            val row = taskArr.optJSONObject(i) ?: continue
            val gid = row.optString("group_id").takeUnless { it.isEmpty() || it == "null" }
            val statusStr = row.optString("status")
            val progVal = row.optInt("progress", if (statusStr == "Done") 100 else 0).coerceIn(0, 100)
            tasks += SubjectTaskItem(
                id = row.optString("id"),
                title = row.optString("title"),
                isUrgent = row.optInt("priority") == 1,
                isGroup = gid != null,
                due = row.optString("deadline"),
                completed = statusStr == "Done" || progVal == 100,
                subject = row.optString("subject"),
                status = statusStr,
                progress = progVal,
                reminderOffsetsMinutes = TaskProgressUtils.parseReminderOffsets(row.optString("reminder_offsets")),
                groupId = gid,
                groupName = gid?.let { groups[it] } ?: ""
            )
        }

        if (!isTeacher) {
            val clsArr = state.optJSONArray("classrooms") ?: JSONArray()
            for (i in 0 until clsArr.length()) {
                val c = clsArr.optJSONObject(i) ?: continue
                val clsName = c.optString("name")
                val subjectName = c.optString("subject_name").ifBlank { clsName }
                val ctArr = c.optJSONArray("tasks") ?: JSONArray()
                for (j in 0 until ctArr.length()) {
                    val ct = ctArr.optJSONObject(j) ?: continue
                    val mySub = ct.optJSONObject("my_submission")
                    val hasSub = mySub != null && mySub.optString("id").isNotBlank()
                    tasks += SubjectTaskItem(
                        id = "cls_${ct.optString("id")}",
                        title = "[Kelas $clsName] ${ct.optString("title")}",
                        isUrgent = true,
                        isGroup = false,
                        due = ct.optString("deadline"),
                        completed = hasSub,
                        subject = subjectName,
                        reminderOffsetsMinutes = TaskProgressUtils.parseReminderOffsets(ct.optString("reminder_offsets"))
                    )
                }
            }
        }

        val schedules = mutableListOf<ScheduleItem>()
        val schedArr = state.optJSONArray("schedules") ?: JSONArray()
        for (i in 0 until schedArr.length()) {
            val s = schedArr.optJSONObject(i) ?: continue
            schedules += ScheduleItem(
                id = s.optString("id"),
                subject = s.optString("subject"),
                day = s.optString("day"),
                startTime = s.optString("start_time"),
                endTime = s.optString("end_time"),
                room = s.optString("room"),
                teacher = s.optString("teacher")
            )
        }

        val events = mutableListOf<CalendarEventItem>()
        val rawEvents = repository.loadCalendarEventsJson()
        if (rawEvents.isNotBlank()) {
            runCatching {
                val evArr = JSONArray(rawEvents)
                for (i in 0 until evArr.length()) {
                    val o = evArr.optJSONObject(i) ?: continue
                    events += CalendarEventItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        scope = o.optString("scope", "personal"),
                        groupId = o.optString("groupId").takeIf { it.isNotBlank() },
                        groupName = o.optString("groupName"),
                        eventDate = o.optString("eventDate"),
                        startTime = o.optString("startTime", "09:00"),
                        endTime = o.optString("endTime").takeIf { it.isNotBlank() },
                        marker = o.optString("marker", "#498EE2"),
                        notes = o.optString("notes"),
                        reminderOffsetsMinutes = TaskProgressUtils.parseReminderOffsets(
                            o.optString("reminderOffsets").ifBlank { "1440,60" }
                        )
                    )
                }
            }
        }

        syncAll(context, tasks, schedules, events)
    }

    fun scheduleBackgroundSync(context: Context, delayMs: Long = BACKGROUND_SYNC_INTERVAL_MS) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_POLL_CLASSROOM_SYNC
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BACKGROUND_SYNC,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + delayMs
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelBackgroundSync(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_POLL_CLASSROOM_SYNC
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BACKGROUND_SYNC,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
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

    private fun channelIdForCategory(category: ReminderCategory): String = when (category) {
        ReminderCategory.SCHEDULE -> CHANNEL_SCHEDULE_ID
        ReminderCategory.CLASSROOM, ReminderCategory.WARNING -> CHANNEL_CLASSROOM_ID
        ReminderCategory.TASK, ReminderCategory.EVENT -> CHANNEL_TASKS_ID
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
        val channelId = channelIdForCategory(category)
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
        val notif = buildNotification(context, channelId, title, body, tapPendingIntent)
        nm.notify(notificationId, notif)
        vibrateBrutally(context)
        return true
    }

    fun sendTestNotification(context: Context): Boolean {
        return postReminderNotification(
            context = context,
            notificationId = 9901,
            title = "Pengingat JadwalStudio Aktif",
            body = "Notifikasi tugas kelas baru, deadline kustom, dan getaran brutal siap berjalan.",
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

    fun postNewClassroomTaskNotification(
        context: Context,
        classroomTaskId: String,
        classroomName: String,
        teacherName: String,
        taskTitle: String,
        deadline: String
    ): Boolean {
        val notifId = 700000 + ((classroomTaskId.hashCode() and 0x7fffffff) % 90000)
        val who = teacherName.ifBlank { "Guru" }
        val clsLabel = classroomName.ifBlank { "Kelas" }
        val dueLabel = if (deadline.isNotBlank()) TaskDateUtils.formatDeadlineSummary(deadline) else ""
        val body = buildString {
            append("$who menambahkan tugas baru \"$taskTitle\" di $clsLabel.")
            if (dueLabel.isNotBlank()) append(" Deadline: $dueLabel")
        }
        return postReminderNotification(
            context = context,
            notificationId = notifId,
            title = "Tugas Baru di $clsLabel",
            body = body,
            category = ReminderCategory.CLASSROOM,
            targetTaskId = "cls_$classroomTaskId",
            openScheduleTab = false
        )
    }

    fun postNewGroupTaskNotification(
        context: Context,
        taskId: String,
        groupName: String,
        taskTitle: String,
        deadline: String
    ): Boolean {
        val notifId = 750000 + ((taskId.hashCode() and 0x7fffffff) % 45000)
        val groupLabel = groupName.ifBlank { "Kelompok" }
        val dueLabel = if (deadline.isNotBlank()) TaskDateUtils.formatDeadlineSummary(deadline) else ""
        val body = buildString {
            append("Tugas kelompok baru \"$taskTitle\" di $groupLabel.")
            if (dueLabel.isNotBlank()) append(" Deadline: $dueLabel")
        }
        return postReminderNotification(
            context = context,
            notificationId = notifId,
            title = "Tugas Kelompok: $groupLabel",
            body = body,
            category = ReminderCategory.TASK,
            targetTaskId = taskId,
            openScheduleTab = false
        )
    }

    fun postGroupTaskSubmittedNotification(
        context: Context,
        taskId: String,
        groupName: String,
        submitterName: String,
        taskTitle: String
    ): Boolean {
        val notifId = 760000 + ((taskId.hashCode() and 0x7fffffff) % 35000)
        val groupLabel = groupName.ifBlank { "Kelompok" }
        val who = submitterName.ifBlank { "Anggota" }
        return postReminderNotification(
            context = context,
            notificationId = notifId,
            title = "Tugas Selesai (Pending): $groupLabel",
            body = "$who menyelesaikan tugas \"$taskTitle\" (100%). Ketuk untuk Accept atau Deny.",
            category = ReminderCategory.CLASSROOM,
            targetTaskId = taskId,
            openScheduleTab = false
        )
    }

    fun postGroupTaskReviewedNotification(
        context: Context,
        taskId: String,
        groupName: String,
        taskTitle: String,
        approved: Boolean,
        leaderNote: String = ""
    ): Boolean {
        val notifId = 795000 + ((taskId.hashCode() and 0x7fffffff) % 35000)
        val groupLabel = groupName.ifBlank { "Kelompok" }
        val title = if (approved) {
            "Tugas Di-Approve Ketua: $groupLabel"
        } else {
            "Tugas Ditolak Ketua: $groupLabel"
        }
        val body = if (approved) {
            "Tugas \"$taskTitle\" telah diterima (Approve) oleh Ketua."
        } else {
            buildString {
                append("Tugas \"$taskTitle\" ditolak (Deny) dan progres turun ke 0%.")
                if (leaderNote.isNotBlank()) append(" Note Ketua: $leaderNote")
            }
        }
        return postReminderNotification(
            context = context,
            notificationId = notifId,
            title = title,
            body = body,
            category = ReminderCategory.CLASSROOM,
            targetTaskId = taskId,
            openScheduleTab = false
        )
    }

    fun postUpdateNotification(
        context: Context,
        versionCode: Int,
        versionName: String,
        changelog: String
    ): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        val tapIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pendingIntent = PendingIntent.getActivity(
            context,
            versionCode,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = buildNotification(
            context = context,
            channelId = CHANNEL_UPDATES_ID,
            title = "Update JadwalStudio v$versionName tersedia",
            body = changelog.ifBlank { "Ketuk untuk mengunduh versi terbaru." },
            tapPendingIntent = pendingIntent
        )
        nm.notify(9100 + versionCode, notif)
        vibrateBrutally(context)
        return true
    }

    /** Parses Postgres/ISO timestamps into UTC epoch milliseconds (API 24 compatible). */
    fun parseServerTimestampMillis(raw: String): Long? {
        val trimmed = raw.trim()
        val match = TS_REGEX.matchEntire(trimmed) ?: return null
        val datePart = match.groupValues[1]
        val timePart = match.groupValues[2]
        val tzPart = match.groupValues[3]
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = if (tzPart.isNotBlank()) TimeZone.getTimeZone("UTC") else TimeZone.getDefault()
            }
            val baseMillis = sdf.parse("${datePart}T$timePart")?.time ?: return null
            if (tzPart.isBlank() || tzPart == "Z") return baseMillis
            val sign = if (tzPart.startsWith("-")) -1 else 1
            val digits = tzPart.drop(1).replace(":", "")
            val hours = digits.take(2).toIntOrNull() ?: 0
            val mins = if (digits.length >= 4) digits.substring(2, 4).toIntOrNull() ?: 0 else 0
            val offsetMillis = sign * ((hours * 60L) + mins) * 60_000L
            baseMillis - offsetMillis
        }.getOrNull()
    }

    private fun buildNotification(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        tapPendingIntent: PendingIntent
    ): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
                .setPriority(Notification.PRIORITY_HIGH)
                .setVibrate(BRUTAL_VIBRATION_PATTERN)
                .setDefaults(Notification.DEFAULT_SOUND or Notification.DEFAULT_LIGHTS)
        }
        return builder
            .setSmallIcon(R.drawable.logo_header)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .build()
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
