package com.jadwalstudio.app.utils

import com.jadwalstudio.app.ui.screens.SubjectTaskItem
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object TaskDateUtils {
    private val parserPool = ThreadLocal.withInitial {
        val locales = listOf(Locale("id", "ID"), Locale.ENGLISH)
        val patterns = listOf("yyyy-MM-dd", "d MMM yyyy", "d MMMM yyyy", "dd/MM/yyyy")
        locales.flatMap { locale ->
            patterns.map { pattern ->
                SimpleDateFormat(pattern, locale).apply { isLenient = false }
            }
        }
    }

    private val isoFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
    }

    private val displayDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))
    }

    private val isoDateTimeRegex = Regex("^(\\d{4}-\\d{2}-\\d{2})T(\\d{1,2}):(\\d{2})(?::[0-5]\\d)?$")
    private val trailingTimeRegex = Regex("^(.+?)(?:\\s+|\\s*•\\s*)(\\d{1,2})[:.](\\d{2})(?::[0-5]\\d)?$")
    private val pureTimeRegex = Regex("^(\\d{1,2})[:.](\\d{2})$")

    private fun formatValidatedTime(hourStr: String, minuteStr: String): String {
        val hour = hourStr.toIntOrNull()
        val minute = minuteStr.toIntOrNull()
        require(hour != null && minute != null && hour in 0..23 && minute in 0..59) {
            "Jam deadline tidak valid (gunakan format 00:00–23:59)."
        }
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute)
    }

    private fun splitDateAndTime(value: String): Pair<String, String?> {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return "" to null
        isoDateTimeRegex.matchEntire(trimmed)?.let { match ->
            return match.groupValues[1] to formatValidatedTime(match.groupValues[2], match.groupValues[3])
        }
        trailingTimeRegex.matchEntire(trimmed)?.let { match ->
            return match.groupValues[1].trim() to formatValidatedTime(match.groupValues[2], match.groupValues[3])
        }
        return trimmed to null
    }

    private fun parse(value: String): Date? {
        for (format in parserPool.get()!!) {
            val position = ParsePosition(0)
            val date = format.parse(value, position)
            if (date != null && position.index == value.length) return date
        }
        return null
    }

    private fun resolveDate(dateRaw: String): Date? {
        val text = dateRaw.trim().lowercase(Locale.ROOT)
        if (text.isEmpty()) return null
        val days = when (text) {
            "hari ini", "today", "sekarang" -> 0
            "besok", "tomorrow" -> 1
            "lusa" -> 2
            else -> Regex("^(\\d+)\\s*(hari|minggu)( lagi)?$").matchEntire(text)?.let {
                val count = it.groupValues[1].toIntOrNull() ?: throw IllegalArgumentException("Deadline tidak valid.")
                require(count <= 36500) { "Deadline terlalu jauh." }
                count * if (it.groupValues[2] == "minggu") 7 else 1
            }
        }
        return if (days != null) Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }.time
        else parse(dateRaw.trim())
    }

    private fun todayStartMillis(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun daysRemainingFrom(dueDateStr: String, todayStart: Long): Long {
        if (dueDateStr.isBlank()) return Long.MAX_VALUE
        val (dateRaw, _) = runCatching { splitDateAndTime(dueDateStr) }.getOrDefault("" to null)
        val date = if (dateRaw.isNotEmpty()) parse(dateRaw) else null
        date ?: return Long.MAX_VALUE
        // Round rather than truncate so DST changes cannot move a due date by a day.
        return kotlin.math.round((date.time - todayStart) / 86400000.0).toLong()
    }

    fun normalizeTime(timeValue: String): String? {
        val match = pureTimeRegex.matchEntire(timeValue.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute)
    }

    fun extractDatePart(dueDateStr: String): String = runCatching {
        val (dateRaw, _) = splitDateAndTime(dueDateStr)
        if (dateRaw.isEmpty()) return ""
        val date = resolveDate(dateRaw) ?: return ""
        isoFormat.get()!!.format(date)
    }.getOrDefault("")

    fun extractTimePart(dueDateStr: String): String = runCatching {
        splitDateAndTime(dueDateStr).second.orEmpty()
    }.getOrDefault("")

    fun formatDateForPickerButton(dueDateStr: String): String = runCatching {
        val (dateRaw, _) = splitDateAndTime(dueDateStr)
        if (dateRaw.isEmpty()) return ""
        val date = resolveDate(dateRaw) ?: return dueDateStr
        displayDateFormat.get()!!.format(date)
    }.getOrDefault(dueDateStr)

    fun combineDateAndTime(dateValue: String, timeValue: String?): String {
        val dateIso = extractDatePart(dateValue).ifBlank {
            if (dateValue.isBlank()) return ""
            normalizeDeadline(dateValue).let { extractDatePart(it) }
        }
        if (dateIso.isBlank()) return ""
        val cleanTime = timeValue?.let { normalizeTime(it) }
        return if (cleanTime != null) "$dateIso $cleanTime" else dateIso
    }

    fun parseDeadlineMillis(dueDateStr: String): Long? = runCatching {
        val (dateRaw, timePart) = splitDateAndTime(dueDateStr)
        if (dateRaw.isEmpty()) return null
        val date = resolveDate(dateRaw) ?: return null
        val cal = Calendar.getInstance().apply { time = date }
        if (timePart != null) {
            val parts = timePart.split(":")
            cal.set(Calendar.HOUR_OF_DAY, parts[0].toInt())
            cal.set(Calendar.MINUTE, parts[1].toInt())
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        } else {
            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            cal.set(Calendar.SECOND, 59)
            cal.set(Calendar.MILLISECOND, 999)
        }
        cal.timeInMillis
    }.getOrNull()

    fun isOverdue(
        dueDateStr: String,
        completed: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (completed || dueDateStr.isBlank()) return false
        val deadlineMs = parseDeadlineMillis(dueDateStr) ?: return false
        return deadlineMs < nowMillis
    }

    fun normalizeDeadline(value: String): String {
        val (dateRaw, timePart) = splitDateAndTime(value)
        if (dateRaw.isEmpty()) return ""
        val date = resolveDate(dateRaw)
            ?: throw IllegalArgumentException("Pilih tanggal deadline yang valid dan sertakan tahun.")
        val isoDate = isoFormat.get()!!.format(date)
        return if (timePart != null) "$isoDate $timePart" else isoDate
    }

    fun getDaysRemaining(dueDateStr: String, isUrgent: Boolean = false): Long {
        if (dueDateStr.isBlank()) return Long.MAX_VALUE
        return daysRemainingFrom(dueDateStr, todayStartMillis())
    }

    fun getDueStatusLabel(
        dueDateStr: String,
        isUrgent: Boolean = false,
        completed: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (completed) return "Selesai"
        if (dueDateStr.isBlank()) return "Tanpa deadline"
        val days = getDaysRemaining(dueDateStr)
        if (days == Long.MAX_VALUE) return "Tanggal tidak valid"
        if (isOverdue(dueDateStr, completed = false, nowMillis = nowMillis)) return "Terlambat"
        return when {
            days < 0 -> "Terlambat"
            days == 0L -> "Hari ini"
            days == 1L -> "Besok"
            days <= 7 -> "$days hari lagi"
            else -> dueDateStr
        }
    }

    fun formatDeadlineSummary(
        dueDateStr: String,
        completed: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (completed) return "Selesai"
        if (dueDateStr.isBlank()) return "Tanpa deadline"
        val label = getDueStatusLabel(dueDateStr, completed = false, nowMillis = nowMillis)
        val timePart = extractTimePart(dueDateStr)
        return if (timePart.isNotBlank() && !label.contains(timePart)) "$label • $timePart" else label
    }

    fun formatDeadlineBadge(
        dueDateStr: String,
        completed: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (dueDateStr.isBlank()) return "Tanpa deadline"
        val label = getDueStatusLabel(dueDateStr, completed = completed, nowMillis = nowMillis)
        if (label == "Selesai") return "Selesai • $dueDateStr"
        if (dueDateStr.equals(label, ignoreCase = true)) return dueDateStr
        return "$dueDateStr • $label"
    }

    fun sortTasksByPriorityAndDueDate(tasks: List<SubjectTaskItem>): List<SubjectTaskItem> {
        if (tasks.size <= 1) return tasks
        return tasks.map { it to (parseDeadlineMillis(it.due) ?: Long.MAX_VALUE) }
            .sortedWith(compareBy<Pair<SubjectTaskItem, Long>> { it.first.completed }
                .thenBy { it.second }
                .thenByDescending { it.first.isUrgent }
                .thenBy { it.first.title })
            .map { it.first }
    }
}
