package com.jadwalstudio.app.utils

import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class TaskDateUtilsTest {
    @Test fun relativeDatesBecomeFixedDates() {
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        assertEquals(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(tomorrow.time), TaskDateUtils.normalizeDeadline("Besok"))
        assertEquals(1L, TaskDateUtils.getDaysRemaining(TaskDateUtils.normalizeDeadline("Besok")))
        assertEquals(7L, TaskDateUtils.getDaysRemaining(TaskDateUtils.normalizeDeadline("1 Minggu")))
    }
    @Test fun invalidDateIsRejectedInsteadOfGuessed() {
        listOf("2030-02-30", "2026-13-01", "sometime", "2026-01-01garbage", "999999999999 hari").forEach { value ->
            assertThrows(IllegalArgumentException::class.java) { TaskDateUtils.normalizeDeadline(value) }
        }
    }
    @Test fun indonesianAndIsoDatesReferToSameDay() {
        assertEquals("2030-08-28", TaskDateUtils.normalizeDeadline("28 Agustus 2030"))
        assertEquals("2030-08-28", TaskDateUtils.normalizeDeadline("28/08/2030"))
    }
    @Test fun doneIsNeverOverdue() {
        assertEquals("Selesai", TaskDateUtils.getDueStatusLabel("2000-01-01", completed = true))
        assertEquals("Terlambat", TaskDateUtils.getDueStatusLabel("2000-01-01", completed = false))
    }
    @Test fun noDeadlineDoesNotInventADate() {
        assertEquals("", TaskDateUtils.normalizeDeadline(""))
        assertEquals(Long.MAX_VALUE, TaskDateUtils.getDaysRemaining(""))
        assertEquals("Tanpa deadline", TaskDateUtils.getDueStatusLabel(""))
    }

    @Test fun deadlinesPreserveAndNormalizeClockTimes() {
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val expectedTomorrow = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(tomorrow.time)
        assertEquals("$expectedTomorrow 14:30", TaskDateUtils.normalizeDeadline("Besok 14:30"))
        assertEquals("2030-08-28 09:05", TaskDateUtils.normalizeDeadline("28 Agustus 2030 09:05"))
        assertEquals("2030-08-28 23:59", TaskDateUtils.normalizeDeadline("28/08/2030 23:59"))
        assertEquals("2030-08-28 07:15", TaskDateUtils.combineDateAndTime("28/08/2030", "7:15"))
        assertEquals("2030-08-28", TaskDateUtils.extractDatePart("2030-08-28 14:30"))
        assertEquals("14:30", TaskDateUtils.extractTimePart("2030-08-28 14:30"))
    }

    @Test fun invalidClockTimeIsRejected() {
        listOf("2030-08-28 25:00", "2030-08-28 14:75", "14:30").forEach { value ->
            assertThrows(IllegalArgumentException::class.java) { TaskDateUtils.normalizeDeadline(value) }
        }
    }

    @Test fun sameDayOverdueRespectsExactHourAndMinute() {
        val noonToday = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 26, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertTrue(TaskDateUtils.isOverdue("2026-11-26 09:30", completed = false, nowMillis = noonToday))
        assertFalse(TaskDateUtils.isOverdue("2026-11-26 15:00", completed = false, nowMillis = noonToday))
        assertFalse(TaskDateUtils.isOverdue("2026-11-26 09:30", completed = true, nowMillis = noonToday))
        assertEquals("Terlambat", TaskDateUtils.getDueStatusLabel("2026-11-26 09:30", completed = false, nowMillis = noonToday))
        assertEquals("2026-11-26 09:30 • Terlambat", TaskDateUtils.formatDeadlineBadge("2026-11-26 09:30", completed = false, nowMillis = noonToday))
    }

    @Test fun tasksOnSameDaySortByExactClockTime() {
        val evening = com.jadwalstudio.app.ui.screens.SubjectTaskItem(
            id = "2", title = "Sore", isUrgent = true, isGroup = false, due = "2030-08-28 20:00", completed = false, subject = "Matematika"
        )
        val morning = com.jadwalstudio.app.ui.screens.SubjectTaskItem(
            id = "1", title = "Pagi", isUrgent = false, isGroup = false, due = "2030-08-28 08:30", completed = false, subject = "Matematika"
        )
        val sorted = TaskDateUtils.sortTasksByPriorityAndDueDate(listOf(evening, morning))
        assertEquals(listOf("1", "2"), sorted.map { it.id })
    }
}
