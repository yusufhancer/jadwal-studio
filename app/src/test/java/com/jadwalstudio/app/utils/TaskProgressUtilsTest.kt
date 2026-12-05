package com.jadwalstudio.app.utils

import org.junit.Assert.*
import org.junit.Test

class TaskProgressUtilsTest {
    @Test
    fun progressMapsToExactIndonesianStatusAndDbStatus() {
        assertEquals("Belum dikerjakan", TaskProgressUtils.statusLabelForProgress(0))
        assertEquals("In Progress", TaskProgressUtils.statusLabelForProgress(1))
        assertEquals("In Progress", TaskProgressUtils.statusLabelForProgress(55))
        assertEquals("In Progress", TaskProgressUtils.statusLabelForProgress(99))
        assertEquals("Selesai", TaskProgressUtils.statusLabelForProgress(100))
        assertEquals("Belum dikerjakan", TaskProgressUtils.statusLabelForProgress(-10))
        assertEquals("Selesai", TaskProgressUtils.statusLabelForProgress(150))

        assertEquals("To Do", TaskProgressUtils.dbStatusForProgress(0))
        assertEquals("In Progress", TaskProgressUtils.dbStatusForProgress(40))
        assertEquals("Done", TaskProgressUtils.dbStatusForProgress(100))

        assertEquals("Pending", TaskProgressUtils.approvalLabel("pending"))
        assertEquals("Diterima", TaskProgressUtils.approvalLabel("approved"))
        assertEquals("Ditolak", TaskProgressUtils.approvalLabel("rejected"))
        assertEquals("", TaskProgressUtils.approvalLabel("none"))

        assertEquals("Belum dikerjakan", TaskProgressUtils.groupTaskBadgeLabel(0, "none"))
        assertEquals("In Progress", TaskProgressUtils.groupTaskBadgeLabel(50, "none"))
        assertEquals("Pending", TaskProgressUtils.groupTaskBadgeLabel(100, "pending"))
        assertEquals("Diterima", TaskProgressUtils.groupTaskBadgeLabel(100, "approved"))
        assertEquals("Belum dikerjakan • Ditolak", TaskProgressUtils.groupTaskBadgeLabel(0, "rejected"))
    }

    @Test
    fun parsesAndFormatsCustomReminderOffsets() {
        assertEquals(listOf(4320, 1440, 60), TaskProgressUtils.parseReminderOffsets(null))
        assertEquals(listOf(4320, 1440, 60), TaskProgressUtils.parseReminderOffsets("bad,0,-5"))
        assertEquals(listOf(10080, 4320, 120), TaskProgressUtils.parseReminderOffsets("120, 10080, 4320, 120"))
        assertEquals("10080,1440,120", TaskProgressUtils.formatReminderOffsets(listOf(120, 1440, 10080)))
        assertEquals("1 Minggu", TaskProgressUtils.formatReminderChipLabel(10080))
        assertEquals("3 Hari", TaskProgressUtils.formatReminderChipLabel(4320))
        assertEquals("1 Hari", TaskProgressUtils.formatReminderChipLabel(1440))
        assertEquals("1 Jam", TaskProgressUtils.formatReminderChipLabel(60))
        assertEquals("2 Jam", TaskProgressUtils.formatReminderChipLabel(120))
        assertEquals("5 Menit", TaskProgressUtils.formatReminderChipLabel(5))
        assertEquals("45 Menit", TaskProgressUtils.formatReminderChipLabel(45))
        assertEquals(listOf(1440, 60, 5), TaskProgressUtils.parseReminderOffsets("5,60,1440"))
    }
}
