package com.jadwalstudio.app.notifications

import com.jadwalstudio.app.ui.screens.CalendarEventItem
import com.jadwalstudio.app.ui.screens.ScheduleItem
import com.jadwalstudio.app.ui.screens.SubjectTaskItem
import com.jadwalstudio.app.utils.TaskDateUtils
import com.jadwalstudio.app.utils.TaskProgressUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ReminderPlanner {
    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 24 * 60 * MINUTE_MS
    private const val LOOKAHEAD_TASK_MS = 7 * DAY_MS
    private const val LOOKAHEAD_SCHEDULE_MS = DAY_MS
    private const val SCHEDULE_LEAD_MINUTES = 15

    fun buildPlannedReminders(
        tasks: List<SubjectTaskItem>,
        schedules: List<ScheduleItem>,
        events: List<CalendarEventItem>,
        prefs: ReminderPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PlannedReminder> {
        val planned = mutableListOf<PlannedReminder>()
        val usedCodes = mutableSetOf<Int>()

        fun nextUniqueCode(stableKey: String): Int {
            var code = ((stableKey.hashCode() and 0x7fffffff) % 800_000) + 10_000
            while (!usedCodes.add(code)) {
                code = if (code >= 899_999) 10_000 else code + 1
            }
            return code
        }

        if (prefs.taskRemindersEnabled) {
            tasks.filter { !it.completed && it.due.isNotBlank() }.forEach { task ->
                val dateIso = TaskDateUtils.extractDatePart(task.due)
                if (dateIso.isBlank()) return@forEach
                val timePart = TaskDateUtils.extractTimePart(task.due)
                val anchorMillis = if (timePart.isNotBlank()) {
                    TaskDateUtils.parseDeadlineMillis(task.due) ?: return@forEach
                } else {
                    // Tugas lama tanpa jam memakai pukul 08:00 pagi sebagai pengingat default.
                    parseDateTimeMillis(dateIso, "08:00") ?: return@forEach
                }
                val subjectTag = when {
                    task.isGroup && task.groupName.isNotBlank() -> "${task.groupName} • ${task.subject}".trim(' ', '•')
                    task.subject.isNotBlank() -> task.subject
                    else -> if (task.isGroup) "Tugas Kelompok" else "Tugas Individu"
                }

                val customOffsets = task.reminderOffsetsMinutes
                    .filter { it > 0 }
                    .distinct()
                    .sortedDescending()

                val triggers = customOffsets.map { mins ->
                    val label = TaskProgressUtils.formatReminderChipLabel(mins)
                    val titleText = when (mins) {
                        4320 -> "Reminder Deadline H-3: ${task.title}"
                        1440 -> "Reminder Deadline H-1: ${task.title}"
                        60 -> "1 Jam Lagi Deadline: ${task.title}"
                        else -> "Pengingat $label: ${task.title}"
                    }
                    Triple(
                        mins * MINUTE_MS,
                        "OFF_$mins",
                        titleText to
                            if (timePart.isNotBlank()) "$label sebelum tenggat (${task.due})" else "$label sebelum tenggat ($dateIso)"
                    )
                } + Triple(
                    0L,
                    "DUE",
                    (if (timePart.isNotBlank()) "Deadline Sekarang: ${task.title}" else "Hari Ini Deadline: ${task.title}") to
                        (if (timePart.isNotBlank()) "Batas akhir pukul $timePart hari ini" else "Tenggat hari ini ($dateIso)")
                )

                triggers.forEach { (offsetMs, suffix, titleAndWhen) ->
                    val triggerAt = anchorMillis - offsetMs
                    if (triggerAt <= nowMillis) return@forEach
                    val (titleText, whenDesc) = titleAndWhen
                    val stableKey = "TASK:${task.id}:$suffix:$triggerAt"
                    planned += PlannedReminder(
                        requestCode = nextUniqueCode(stableKey),
                        stableKey = stableKey,
                        category = ReminderCategory.TASK,
                        triggerAtMillis = triggerAt,
                        title = titleText,
                        body = "$subjectTag • $whenDesc",
                        targetTaskId = task.id,
                        openScheduleTab = false
                    )
                }
            }
        }

        if (prefs.scheduleRemindersEnabled) {
            schedules.forEach { schedule ->
                val dayConst = parseIndonesianDayOfWeek(schedule.day) ?: return@forEach
                val nextClassMillis = nextWeeklyOccurrenceMillis(dayConst, schedule.startTime, nowMillis) ?: return@forEach
                val triggerAt = nextClassMillis - SCHEDULE_LEAD_MINUTES * MINUTE_MS
                if (triggerAt <= nowMillis) return@forEach
                val stableKey = "SCHED:${schedule.id}:$triggerAt"
                val detailParts = buildList {
                    add("${schedule.day} ${schedule.startTime}")
                    if (schedule.room.isNotBlank()) add(schedule.room)
                    if (schedule.teacher.isNotBlank()) add(schedule.teacher)
                }
                planned += PlannedReminder(
                    requestCode = nextUniqueCode(stableKey),
                    stableKey = stableKey,
                    category = ReminderCategory.SCHEDULE,
                    triggerAtMillis = triggerAt,
                    title = "Kelas ${schedule.subject} ($SCHEDULE_LEAD_MINUTES menit lagi)",
                    body = detailParts.joinToString(" • "),
                    targetTaskId = null,
                    openScheduleTab = true
                )
            }
        }

        if (prefs.eventRemindersEnabled) {
            events.forEach { event ->
                val startMillis = parseDateTimeMillis(event.eventDate, event.startTime.ifBlank { "09:00" })
                    ?: return@forEach
                val offsets = event.reminderOffsetsMinutes
                    .ifEmpty { listOf(1440, 60) }
                    .filter { it > 0 }
                    .distinct()
                    .sortedDescending()
                offsets.forEach { mins ->
                    val triggerAt = startMillis - mins * MINUTE_MS
                    if (triggerAt <= nowMillis) return@forEach
                    val label = TaskProgressUtils.formatReminderChipLabel(mins)
                    val stableKey = "EVENT:${event.id}:$mins:$triggerAt"
                    val bodyLabel = buildList {
                        add("${event.eventDate} ${event.startTime}")
                        if (event.scope == "group" && !event.groupName.isNullOrBlank()) add(event.groupName)
                    }.joinToString(" • ")
                    planned += PlannedReminder(
                        requestCode = nextUniqueCode(stableKey),
                        stableKey = stableKey,
                        category = ReminderCategory.EVENT,
                        triggerAtMillis = triggerAt,
                        title = "Pengingat Event ($label lagi): ${event.title}",
                        body = bodyLabel.ifBlank { event.eventDate },
                        targetTaskId = null,
                        openScheduleTab = true
                    )
                }
            }
        }

        return planned.sortedBy { it.triggerAtMillis }
    }

    fun buildInAppAlerts(
        tasks: List<SubjectTaskItem>,
        schedules: List<ScheduleItem>,
        events: List<CalendarEventItem>,
        prefs: ReminderPreferences,
        nowMillis: Long = System.currentTimeMillis(),
        warnings: List<TaskWarningAlert> = emptyList(),
        currentUserId: String = ""
    ): List<InAppReminderAlert> {
        val alerts = mutableListOf<InAppReminderAlert>()

        warnings.filter { currentUserId.isBlank() || it.targetUserId == currentUserId }.forEachIndexed { idx, w ->
            alerts += InAppReminderAlert(
                id = "warn_${w.id}",
                category = ReminderCategory.WARNING,
                severity = AlertSeverity.OVERDUE,
                title = "Peringatan: ${w.taskTitle}",
                subtitle = "${w.senderName}: ${w.message}",
                badgeText = "PERINGATAN",
                targetTaskId = w.taskId,
                openScheduleTab = false,
                sortOrderMillis = idx.toLong()
            )
        }

        if (prefs.taskRemindersEnabled) {
            tasks.filter { !it.completed && it.due.isNotBlank() }.forEach { task ->
                val deadlineMs = TaskDateUtils.parseDeadlineMillis(task.due) ?: return@forEach
                val overdue = TaskDateUtils.isOverdue(task.due, completed = false, nowMillis = nowMillis)
                val maxLeadMs = (task.reminderOffsetsMinutes.maxOrNull()?.times(MINUTE_MS) ?: 3 * DAY_MS)
                    .coerceAtLeast(3 * DAY_MS)
                    .coerceAtMost(LOOKAHEAD_TASK_MS)
                val withinWindow = deadlineMs - nowMillis <= maxLeadMs
                if (!overdue && !withinWindow) return@forEach
                val diffMs = deadlineMs - nowMillis
                val severity = when {
                    overdue -> AlertSeverity.OVERDUE
                    diffMs <= DAY_MS -> AlertSeverity.URGENT
                    else -> AlertSeverity.UPCOMING
                }
                val subjectTag = if (task.isGroup && task.groupName.isNotBlank()) task.groupName else task.subject
                alerts += InAppReminderAlert(
                    id = "task_${task.id}",
                    category = ReminderCategory.TASK,
                    severity = severity,
                    title = task.title,
                    subtitle = "$subjectTag • ${task.due}".trim(' ', '•'),
                    badgeText = TaskDateUtils.formatDeadlineSummary(task.due, completed = false, nowMillis = nowMillis),
                    targetTaskId = task.id,
                    openScheduleTab = false,
                    sortOrderMillis = deadlineMs
                )
            }
        }

        if (prefs.scheduleRemindersEnabled) {
            schedules.forEach { schedule ->
                val dayConst = parseIndonesianDayOfWeek(schedule.day) ?: return@forEach
                val nextClassMs = nextWeeklyOccurrenceMillis(dayConst, schedule.startTime, nowMillis) ?: return@forEach
                val diffMs = nextClassMs - nowMillis
                if (diffMs > LOOKAHEAD_SCHEDULE_MS) return@forEach
                val severity = if (diffMs <= 30 * MINUTE_MS) AlertSeverity.URGENT else AlertSeverity.UPCOMING
                val detail = buildList {
                    add("${schedule.day} ${schedule.startTime}")
                    if (schedule.room.isNotBlank()) add(schedule.room)
                }.joinToString(" • ")
                alerts += InAppReminderAlert(
                    id = "sched_${schedule.id}",
                    category = ReminderCategory.SCHEDULE,
                    severity = severity,
                    title = "Jadwal: ${schedule.subject}",
                    subtitle = detail,
                    badgeText = if (diffMs <= 30 * MINUTE_MS) "Sebentar lagi" else schedule.startTime,
                    targetTaskId = null,
                    openScheduleTab = true,
                    sortOrderMillis = nextClassMs
                )
            }
        }

        if (prefs.eventRemindersEnabled) {
            events.forEach { event ->
                val eventMs = parseDateTimeMillis(event.eventDate, event.startTime.ifBlank { "09:00" }) ?: return@forEach
                val diffMs = eventMs - nowMillis
                val maxLeadMs = (event.reminderOffsetsMinutes.maxOrNull()?.times(MINUTE_MS) ?: 2 * DAY_MS)
                    .coerceAtLeast(DAY_MS)
                    .coerceAtMost(7 * DAY_MS)
                if (diffMs < 0 || diffMs > maxLeadMs) return@forEach
                val severity = if (diffMs <= DAY_MS) AlertSeverity.URGENT else AlertSeverity.UPCOMING
                alerts += InAppReminderAlert(
                    id = "event_${event.id}",
                    category = ReminderCategory.EVENT,
                    severity = severity,
                    title = event.title,
                    subtitle = "${event.eventDate} • ${event.startTime}",
                    badgeText = if (diffMs <= DAY_MS) "Hari ini/Besok" else "Event Dekat",
                    targetTaskId = null,
                    openScheduleTab = true,
                    sortOrderMillis = eventMs
                )
            }
        }

        return alerts.sortedWith(
            compareBy<InAppReminderAlert> { it.category != ReminderCategory.WARNING }
                .thenBy { it.severity }
                .thenBy { it.sortOrderMillis }
        )
    }

    internal fun parseDateTimeMillis(dateStr: String, timeStr: String): Long? = runCatching {
        val dateIso = TaskDateUtils.extractDatePart(dateStr).ifBlank { return null }
        val cleanTime = TaskDateUtils.normalizeTime(timeStr) ?: "09:00"
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val parsedDate = dateFmt.parse(dateIso) ?: return null
        val (h, m) = cleanTime.split(":").map { it.toInt() }
        Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }.getOrNull()

    internal fun parseIndonesianDayOfWeek(dayName: String): Int? = when (dayName.trim().lowercase(Locale.ROOT)) {
        "senin", "monday" -> Calendar.MONDAY
        "selasa", "tuesday" -> Calendar.TUESDAY
        "rabu", "wednesday" -> Calendar.WEDNESDAY
        "kamis", "thursday" -> Calendar.THURSDAY
        "jumat", "jum'at", "friday" -> Calendar.FRIDAY
        "sabtu", "saturday" -> Calendar.SATURDAY
        "minggu", "ahad", "sunday" -> Calendar.SUNDAY
        else -> null
    }

    internal fun nextWeeklyOccurrenceMillis(targetDayOfWeek: Int, startTime: String, nowMillis: Long): Long? {
        val cleanTime = TaskDateUtils.normalizeTime(startTime) ?: return null
        val (hh, mm) = cleanTime.split(":").map { it.toInt() }
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hh)
            set(Calendar.MINUTE, mm)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            while (get(Calendar.DAY_OF_WEEK) != targetDayOfWeek || timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return candidate.timeInMillis
    }
}
