package com.jadwalstudio.app.notifications

import com.jadwalstudio.app.ui.screens.CalendarEventItem
import com.jadwalstudio.app.ui.screens.ScheduleItem
import com.jadwalstudio.app.ui.screens.SubjectTaskItem
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class ReminderPlannerTest {

    private fun calMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun schedulesH3H1OneHourAndExactTimeForFutureTaskWithClock() {
        val now = calMillis(2026, Calendar.NOVEMBER, 20, 9, 0)
        val task = SubjectTaskItem(
            id = "task-1",
            title = "Presentasi PPLG",
            isUrgent = true,
            isGroup = true,
            groupName = "Tim Alpha",
            subject = "Projek PPLG",
            due = "2026-11-26 14:30",
            completed = false
        )
        val planned = ReminderPlanner.buildPlannedReminders(
            tasks = listOf(task),
            schedules = emptyList(),
            events = emptyList(),
            prefs = ReminderPreferences(),
            nowMillis = now
        )
        assertEquals(4, planned.size)
        assertEquals(calMillis(2026, Calendar.NOVEMBER, 23, 14, 30), planned[0].triggerAtMillis)
        assertEquals(calMillis(2026, Calendar.NOVEMBER, 25, 14, 30), planned[1].triggerAtMillis)
        assertEquals(calMillis(2026, Calendar.NOVEMBER, 26, 13, 30), planned[2].triggerAtMillis)
        assertEquals(calMillis(2026, Calendar.NOVEMBER, 26, 14, 30), planned[3].triggerAtMillis)
        assertTrue(planned[0].title.contains("H-3"))
        assertTrue(planned[1].title.contains("H-1"))
        assertTrue(planned[2].title.contains("1 Jam"))
        assertTrue(planned[3].title.contains("Deadline Sekarang"))
    }

    @Test
    fun completedTasksAndDisabledPrefsDoNotScheduleAlarms() {
        val now = calMillis(2026, Calendar.NOVEMBER, 20, 9, 0)
        val doneTask = SubjectTaskItem(
            id = "t-done",
            title = "Sudah Beres",
            isUrgent = false,
            isGroup = false,
            subject = "Matematika",
            due = "2026-11-26 14:30",
            completed = true
        )
        val openTask = doneTask.copy(id = "t-open", completed = false)

        val noneForDone = ReminderPlanner.buildPlannedReminders(
            tasks = listOf(doneTask),
            schedules = emptyList(),
            events = emptyList(),
            prefs = ReminderPreferences(),
            nowMillis = now
        )
        assertTrue(noneForDone.isEmpty())

        val disabledTaskPref = ReminderPlanner.buildPlannedReminders(
            tasks = listOf(openTask),
            schedules = emptyList(),
            events = emptyList(),
            prefs = ReminderPreferences(taskRemindersEnabled = false),
            nowMillis = now
        )
        assertTrue(disabledTaskPref.isEmpty())
    }

    @Test
    fun schedulesFifteenMinutesBeforeClassAndEventReminders() {
        // 2026-11-23 is Monday (Senin) at 06:30
        val now = calMillis(2026, Calendar.NOVEMBER, 23, 6, 30)
        val sched = ScheduleItem(
            id = "sch-1",
            subject = "Bahasa Indonesia",
            day = "Senin",
            startTime = "07:30",
            endTime = "09:00",
            room = "Lab 2",
            teacher = "Bu Ani"
        )
        val event = CalendarEventItem(
            id = "ev-1",
            title = "Rapat Kelompok",
            scope = "group",
            groupName = "Tim PPLG",
            eventDate = "2026-11-26",
            startTime = "10:00"
        )
        val planned = ReminderPlanner.buildPlannedReminders(
            tasks = emptyList(),
            schedules = listOf(sched),
            events = listOf(event),
            prefs = ReminderPreferences(),
            nowMillis = now
        )
        val schedAlarm = planned.first { it.category == ReminderCategory.SCHEDULE }
        assertEquals(calMillis(2026, Calendar.NOVEMBER, 23, 7, 15), schedAlarm.triggerAtMillis)
        assertTrue(schedAlarm.openScheduleTab)

        val eventAlarms = planned.filter { it.category == ReminderCategory.EVENT }
        assertEquals(2, eventAlarms.size)
        assertEquals(calMillis(2026, Calendar.NOVEMBER, 25, 10, 0), eventAlarms[0].triggerAtMillis)
        assertEquals(calMillis(2026, Calendar.NOVEMBER, 26, 9, 0), eventAlarms[1].triggerAtMillis)
    }

    @Test
    fun inAppAlertsSortOverdueBeforeUrgentBeforeUpcoming() {
        val now = calMillis(2026, Calendar.NOVEMBER, 26, 12, 0)
        val overdueTask = SubjectTaskItem(
            id = "overdue",
            title = "Telat Pagi",
            isUrgent = false,
            isGroup = false,
            subject = "Matematika",
            due = "2026-11-26 09:00",
            completed = false
        )
        val soonTask = SubjectTaskItem(
            id = "soon",
            title = "Sore Ini",
            isUrgent = false,
            isGroup = false,
            subject = "PPLG",
            due = "2026-11-26 18:00",
            completed = false
        )
        val h2Task = SubjectTaskItem(
            id = "h2",
            title = "Dua Hari Lagi",
            isUrgent = false,
            isGroup = false,
            subject = "Biologi",
            due = "2026-11-28 20:00",
            completed = false
        )
        val alerts = ReminderPlanner.buildInAppAlerts(
            tasks = listOf(h2Task, soonTask, overdueTask),
            schedules = emptyList(),
            events = emptyList(),
            prefs = ReminderPreferences(),
            nowMillis = now
        )
        assertEquals(listOf("task_overdue", "task_soon", "task_h2"), alerts.map { it.id })
        assertEquals(AlertSeverity.OVERDUE, alerts[0].severity)
        assertEquals(AlertSeverity.URGENT, alerts[1].severity)
        assertEquals(AlertSeverity.UPCOMING, alerts[2].severity)
    }

    @Test
    fun supportsCustomReminderOffsetsOnTasksAndEventsAndPrioritizesWarnings() {
        val now = calMillis(2026, Calendar.DECEMBER, 1, 8, 0)
        val task = SubjectTaskItem(
            id = "custom-1",
            title = "Tugas Dengan 1 Minggu + 2 Jam",
            isUrgent = false,
            isGroup = false,
            subject = "Matematika",
            due = "2026-12-10 15:00",
            completed = false,
            reminderOffsetsMinutes = listOf(10080, 120)
        )
        val event = CalendarEventItem(
            id = "ev-custom",
            title = "Ujian Praktik",
            eventDate = "2026-12-12",
            startTime = "08:00",
            reminderOffsetsMinutes = listOf(10080, 1440)
        )
        val planned = ReminderPlanner.buildPlannedReminders(
            tasks = listOf(task),
            schedules = emptyList(),
            events = listOf(event),
            prefs = ReminderPreferences(),
            nowMillis = now
        )
        val taskTriggers = planned.filter { it.targetTaskId == "custom-1" }.map { it.triggerAtMillis }
        assertEquals(
            listOf(
                calMillis(2026, Calendar.DECEMBER, 3, 15, 0),
                calMillis(2026, Calendar.DECEMBER, 10, 13, 0),
                calMillis(2026, Calendar.DECEMBER, 10, 15, 0)
            ),
            taskTriggers
        )
        val eventTriggers = planned.filter { it.category == ReminderCategory.EVENT }.map { it.triggerAtMillis }
        assertEquals(
            listOf(
                calMillis(2026, Calendar.DECEMBER, 5, 8, 0),
                calMillis(2026, Calendar.DECEMBER, 11, 8, 0)
            ),
            eventTriggers
        )

        val warning = TaskWarningAlert(
            id = "w-1",
            taskId = "custom-1",
            taskTitle = "Tugas Kelompok",
            groupName = "Tim PPLG",
            senderName = "Ketua Tim",
            targetUserId = "u1",
            message = "Tolong segera update progres",
            createdAt = "2026-12-01T08:00:00Z"
        )
        val alerts = ReminderPlanner.buildInAppAlerts(
            tasks = listOf(task.copy(due = "2026-12-01 10:00")),
            schedules = emptyList(),
            events = emptyList(),
            prefs = ReminderPreferences(),
            nowMillis = now,
            warnings = listOf(warning),
            currentUserId = "u1"
        )
        assertEquals(ReminderCategory.WARNING, alerts.first().category)
        assertEquals("PERINGATAN", alerts.first().badgeText)
    }

    @Test
    fun parsesSupabaseServerTimestampsConsistentlyAndProvidesBrutalVibrationPattern() {
        val pgSpace = ReminderScheduler.parseServerTimestampMillis("2026-12-05 02:48:26.9694+00")
        val isoZ = ReminderScheduler.parseServerTimestampMillis("2026-12-05T02:48:26Z")
        val isoPlus7 = ReminderScheduler.parseServerTimestampMillis("2026-12-05T09:48:26+07:00")
        assertNotNull(pgSpace)
        assertEquals(pgSpace, isoZ)
        assertEquals(isoZ, isoPlus7)
        assertNull(ReminderScheduler.parseServerTimestampMillis("invalid"))

        val pattern = ReminderScheduler.BRUTAL_VIBRATION_PATTERN
        assertTrue(pattern.size >= 6)
        assertTrue(pattern.sum() >= 2500L)
    }
}
