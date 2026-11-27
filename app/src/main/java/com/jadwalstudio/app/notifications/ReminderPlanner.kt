package com.jadwalstudio.app.notifications

import com.jadwalstudio.app.ui.screens.CalendarEventItem
import com.jadwalstudio.app.ui.screens.ScheduleItem
import com.jadwalstudio.app.ui.screens.SubjectTaskItem
import com.jadwalstudio.app.utils.TaskDateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ReminderPlanner {
    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 60 * MINUTE_MS
    private const val DAY_MS = 24 * HOUR_MS
    private const val LOOKAHEAD_TASK_MS = 3 * DAY_MS
    private const val LOOKAHEAD_SCHEDULE_MS = 24 * HOUR_MS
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
                val offsets = if (timePart.isNotBlank()) {
                    listOf(
                        Triple(3 * DAY_MS, "H3", "Reminder Deadline H-3: ${task.title}"),
                        Triple(1 * DAY_MS, "H1", "Reminder Deadline H-1: ${task.title}"),
                        Triple(1 * HOUR_MS, "H1J", "1 Jam Lagi Deadline: ${task.title}"),
                        Triple(0L, "DUE", "Deadline Sekarang: ${task.title}")
                    )
                } else {
                    listOf(
                        Triple(3 * DAY_MS, "H3", "Reminder Deadline H-3: ${task.title}"),
                        Triple(1 * DAY_MS, "H1", "Reminder Deadline H-1: ${task.title}"),
                        Triple(0L, "DUE", "Hari Ini Deadline: ${task.title}")
                    )
                }

                offsets.forEach { (offsetMs, suffix, titleText) ->
                    val triggerAt = anchorMillis - offsetMs
                    if (triggerAt <= nowMillis) return@forEach
                    val stableKey = "TASK:${task.id}:$suffix:$triggerAt"
                    val whenDesc = when (suffix) {
                        "H3" -> "3 hari lagi (${task.due})"
                        "H1" -> if (timePart.isNotBlank()) "Besok pukul $timePart" else "Besok ($dateIso)"
                        "H1J" -> "1 jam lagi pukul $timePart"
                        else -> if (timePart.isNotBlank()) "Batas akhir pukul $timePart hari ini" else "Tenggat hari ini ($dateIso)"
                    }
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
                val offsets = listOf(
                    Triple(1 * DAY_MS, "EVH1", "Besok ada event: ${event.title}"),
                    Triple(1 * HOUR_MS, "EV1J", "Event 1 jam lagi: ${event.title}")
                )
                offsets.forEach { (offsetMs, suffix, titleText) ->
                    val triggerAt = startMillis - offsetMs
                    if (triggerAt <= nowMillis) return@forEach
                    val stableKey = "EVENT:${event.id}:$suffix:$triggerAt"
                    val label = buildList {
                        add("${event.eventDate} ${event.startTime}")
                        if (event.scope == "group" && !event.groupName.isNullOrBlank()) add(event.groupName)
                    }.joinToString(" • ")
                    planned += PlannedReminder(
                        requestCode = nextUniqueCode(stableKey),
                        stableKey = stableKey,
                        category = ReminderCategory.EVENT,
                        triggerAtMillis = triggerAt,
                        title = titleText,
                        body = label.ifBlank { event.eventDate },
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
        nowMillis: Long = System.currentTimeMillis()
    ): List<InAppReminderAlert> {
        val alerts = mutableListOf<InAppReminderAlert>()

        if (prefs.taskRemindersEnabled) {
            tasks.filter { !it.completed && it.due.isNotBlank() }.forEach { task ->
                val deadlineMs = TaskDateUtils.parseDeadlineMillis(task.due) ?: return@forEach
                val overdue = TaskDateUtils.isOverdue(task.due, completed = false, nowMillis = nowMillis)
                val withinWindow = deadlineMs - nowMillis <= LOOKAHEAD_TASK_MS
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
                if (diffMs < 0 || diffMs > 2 * DAY_MS) return@forEach
                val severity = if (diffMs <= DAY_MS) AlertSeverity.URGENT else AlertSeverity.UPCOMING
                alerts += InAppReminderAlert(
                    id = "event_${event.id}",
                    category = ReminderCategory.EVENT,
                    severity = severity,
                    title = event.title,
                    subtitle = "${event.eventDate} • ${event.startTime}",
                    badgeText = if (diffMs <= DAY_MS) "Hari ini/Besok" else "H-2 Event",
                    targetTaskId = null,
                    openScheduleTab = true,
                    sortOrderMillis = eventMs
                )
            }
        }

        return alerts.sortedWith(
            compareBy<InAppReminderAlert> { it.severity }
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
