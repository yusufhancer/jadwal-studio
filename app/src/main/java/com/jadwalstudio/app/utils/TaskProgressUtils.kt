package com.jadwalstudio.app.utils

object TaskProgressUtils {
    val PRESET_REMINDER_MINUTES = listOf(10080, 4320, 1440, 60)

    fun clampProgress(value: Int): Int = value.coerceIn(0, 100)

    fun statusLabelForProgress(progress: Int): String = when (clampProgress(progress)) {
        0 -> "Belum dikerjakan"
        100 -> "Selesai"
        else -> "In Progress"
    }

    fun dbStatusForProgress(progress: Int): String = when (clampProgress(progress)) {
        0 -> "To Do"
        100 -> "Done"
        else -> "In Progress"
    }

    fun approvalLabel(approvalStatus: String): String = when (approvalStatus.lowercase()) {
        "pending" -> "Pending"
        "approved" -> "Diterima"
        "rejected" -> "Ditolak"
        else -> ""
    }

    fun groupTaskBadgeLabel(progress: Int, approvalStatus: String): String = when (approvalStatus.lowercase()) {
        "approved" -> "Diterima"
        "pending" -> "Pending"
        "rejected" -> if (clampProgress(progress) == 0) "Belum dikerjakan • Ditolak" else statusLabelForProgress(progress)
        else -> statusLabelForProgress(progress)
    }

    fun parseReminderOffsets(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return listOf(4320, 1440, 60)
        val parsed = raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it > 0 && it <= 365 * 24 * 60 }
            .distinct()
            .sortedDescending()
        return if (parsed.isEmpty()) listOf(4320, 1440, 60) else parsed
    }

    fun formatReminderOffsets(offsets: List<Int>): String {
        val clean = offsets.filter { it > 0 && it <= 365 * 24 * 60 }.distinct().sortedDescending()
        return clean.joinToString(",")
    }

    fun formatReminderChipLabel(minutes: Int): String {
        if (minutes <= 0) return "Saat tenggat"
        val weekMins = 7 * 24 * 60
        val dayMins = 24 * 60
        return when {
            minutes % weekMins == 0 -> "${minutes / weekMins} Minggu"
            minutes % dayMins == 0 -> "${minutes / dayMins} Hari"
            minutes % 60 == 0 -> "${minutes / 60} Jam"
            else -> "$minutes Menit"
        }
    }
}
