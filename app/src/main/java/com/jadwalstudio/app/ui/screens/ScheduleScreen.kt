package com.jadwalstudio.app.ui.screens

import com.jadwalstudio.app.ui.theme.LoraFontFamily
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jadwalstudio.app.R
import com.jadwalstudio.app.ui.components.AppBottomNavigationBar
import com.jadwalstudio.app.ui.components.AppHeader
import com.jadwalstudio.app.ui.components.BottomNavTab
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Model Data Jadwal Pelajaran (PRD 1.5 Bagian 5a, 5b & 18)
data class ScheduleItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val subject: String,
    val day: String,
    val startTime: String,
    val endTime: String,
    val room: String = "",
    val teacher: String = "",
    val note: String = ""
)

// Model Item Agenda Kalender (PRD 1.5 Bagian 5c & FigCraft Node 1071)
sealed class CalendarAgendaItem {
    abstract val timeText: String
    abstract val title: String

    data class Lesson(
        val schedule: ScheduleItem
    ) : CalendarAgendaItem() {
        override val timeText: String get() = "${schedule.startTime} - ${schedule.endTime}"
        override val title: String get() = schedule.subject
    }

    data class Event(
        val event: CalendarEventItem
    ) : CalendarAgendaItem() {
        override val timeText: String get() = if (event.endTime != null) "${event.startTime} - ${event.endTime}" else event.startTime
        override val title: String get() = event.title
    }

    data class TaskDeadline(
        val taskId: String,
        val taskTitle: String,
        val subjectOrGroup: String,
        val deadlineTime: String
    ) : CalendarAgendaItem() {
        override val timeText: String get() = "Deadline: $deadlineTime"
        override val title: String get() = taskTitle
    }
}

enum class ScheduleViewMode {
    MINGGUAN,
    KALENDER
}

// Warna Palet FigCraft
val SchBgCream = Color(0xFFF4F2EC)
val SchHeaderGreen = Color(0xFF4F7366)
val SchDeepGreen = Color(0xFF2E4841)
val SchPillActiveGreen = Color(0xFF4E7266)
val SchPillContainer = Color(0xFFDBE0D4)
val SchCardBorder = Color(0xFFE5E0D3)
val SchMutedText = Color(0xFF7A877F)
val SchBlueEvent = Color(0xFF498EE2)
val SchRedDeadline = Color(0xFFD8544F)
val SchFabGreen = Color(0xFF78988A)

/**
 * Screen Jadwal & Kalender - 100% Sesuai FigCraft Node 504 & 1071 dan PRD 1.5 Bagian 5a, 5b, 5c
 */
@Composable
fun ScheduleScreen(
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToTasks: () -> Unit = {},
    onNavigateToAddSchedule: () -> Unit = {},
    onNavigateToAddEvent: (date: String) -> Unit = {},
    onEditSchedule: (ScheduleItem) -> Unit = {},
    onDeleteSchedule: (String) -> Unit = {},
    scheduleList: List<ScheduleItem> = emptyList(),
    eventList: List<CalendarEventItem> = emptyList(),
    taskDeadlineList: List<CalendarAgendaItem.TaskDeadline> = emptyList(),
    selectedDay: String = "Senin",
    onDaySelected: (String) -> Unit = {},
    onLogout: () -> Unit = {},
    showBottomBar: Boolean = true
) {
    // Tab Segmented Switcher (FigCraft Node 1081: "Jadwal Mingguan" vs "Kalender Bulanan")
    var viewMode by rememberSaveable { mutableStateOf(ScheduleViewMode.MINGGUAN) }

    // Hari Pelajaran Lengkap (Senin s/d Minggu, PRD 1.5 BR-18)
    val days = remember { listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu") }
    val currentDaySchedules = remember(scheduleList, selectedDay) {
        scheduleList.filter { it.day.equals(selectedDay, ignoreCase = true) }
            .sortedBy { it.startTime }
    }
    val lessonDaySet = remember(scheduleList) {
        scheduleList.map { it.day.lowercase(Locale.ROOT) }.toSet()
    }
    val eventDateSet = remember(eventList) {
        eventList.map { it.eventDate }.toSet()
    }
    val deadlineDateSet = remember(taskDeadlineList) {
        val dateRegex = Regex("\\d{4}-\\d{2}-\\d{2}")
        taskDeadlineList.mapNotNull { dateRegex.find(it.deadlineTime)?.value ?: it.deadlineTime.take(10).takeIf(String::isNotBlank) }.toSet()
    }

    var scheduleToDelete by remember { mutableStateOf<ScheduleItem?>(null) }

    // State untuk Kalender Bulanan
    var calendarMonthOffset by rememberSaveable { mutableIntStateOf(0) }
    val calendarInstance = remember(calendarMonthOffset) {
        Calendar.getInstance().apply {
            add(Calendar.MONTH, calendarMonthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val currentMonthName = remember(calendarInstance) {
        SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(calendarInstance.time)
    }

    var selectedCalendarDate by rememberSaveable {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().time))
    }

    // Hitung agenda untuk tanggal terpilih di Kalender
    val selectedDayNameIndonesia = remember(selectedCalendarDate) {
        runCatching {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(selectedCalendarDate)
            SimpleDateFormat("EEEE", Locale("id", "ID")).format(date ?: Calendar.getInstance().time)
        }.getOrDefault("Senin")
    }

    val selectedDateDisplay = remember(selectedCalendarDate) {
        runCatching {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(selectedCalendarDate)
            SimpleDateFormat("EEEE, d MMM yyyy", Locale("id", "ID")).format(date ?: Calendar.getInstance().time)
        }.getOrDefault(selectedCalendarDate)
    }

    // Filter agenda hari ini di kalender
    val agendaItems = remember(selectedCalendarDate, scheduleList, eventList, taskDeadlineList, selectedDayNameIndonesia) {
        val list = mutableListOf<CalendarAgendaItem>()

        // 1. Jadwal Pelajaran yang jatuh pada hari tersebut (misal tiap Rabu)
        val lessons = scheduleList.filter { it.day.equals(selectedDayNameIndonesia, ignoreCase = true) }
            .map { CalendarAgendaItem.Lesson(it) }
        list.addAll(lessons)

        // 2. Event yang jatuh pada tanggal spesifik tersebut
        val events = eventList.filter { it.eventDate == selectedCalendarDate }
            .map { CalendarAgendaItem.Event(it) }
        list.addAll(events)

        // 3. Deadline tugas yang jatuh pada tanggal tersebut
        val deadlines = taskDeadlineList.filter { it.deadlineTime.startsWith(selectedCalendarDate) }
        list.addAll(deadlines)

        list.sortedBy { it.timeText }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SchBgCream)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 100.dp)
        ) {
            // 1. Header JadwalStudio (Konsisten dengan FigCraft Node 529 & 1072)
            AppHeader(onLogout = onLogout)

            Spacer(modifier = Modifier.height(14.dp))

            // 2. SEGMENTED TAB SWITCHER (FigCraft Node 1081: 350x44dp, #DBE0D4)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = SchPillContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Tab Jadwal Mingguan
                        val isMingguan = viewMode == ScheduleViewMode.MINGGUAN
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { viewMode = ScheduleViewMode.MINGGUAN },
                            color = if (isMingguan) SchPillActiveGreen else Color.Transparent,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Jadwal Mingguan",
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isMingguan) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isMingguan) Color.White else Color(0xFF19211C)
                                )
                            }
                        }

                        // Tab Kalender Bulanan
                        val isKalender = viewMode == ScheduleViewMode.KALENDER
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { viewMode = ScheduleViewMode.KALENDER },
                            color = if (isKalender) SchPillActiveGreen else Color.Transparent,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Kalender Bulanan",
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isKalender) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isKalender) Color.White else Color(0xFF19211C)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val schEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
            AnimatedContent(
                targetState = viewMode,
                transitionSpec = {
                    (fadeIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(140, easing = androidx.compose.animation.core.FastOutSlowInEasing))) using
                        SizeTransform(clip = false) { _, _ -> snap() }
                },
                label = "schedule_view_mode"
            ) { currentMode ->
            if (currentMode == ScheduleViewMode.MINGGUAN) {
                Column(modifier = Modifier.fillMaxWidth()) {
                // Day Selector Pills (Senin s/d Minggu - FigCraft Node 540)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { dayName ->
                        val isActive = dayName.equals(selectedDay, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onDaySelected(dayName) },
                            color = if (isActive) SchDeepGreen else Color.Transparent,
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isActive) SchDeepGreen else Color(0xFF2E4840)
                            )
                        ) {
                            Text(
                                text = dayName,
                                color = if (isActive) Color.White else Color(0xFF2D332D),
                                fontSize = 13.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Section Title (FigCraft Node 2410)
                Text(
                    text = "Jadwal Pelajaran $selectedDay",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF1C1B17),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Daftar Jadwal atau Empty State
                if (currentDaySchedules.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 36.dp, start = 24.dp, end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ilustrasi_jadwal_empty),
                            contentDescription = "Belum Ada Jadwal",
                            modifier = Modifier.size(220.dp, 150.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Belum Ada Jadwal",
                            fontSize = 20.sp,
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E2621),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Kamu belum menambahkan jadwal pelajaran pada hari $selectedDay.\nYuk, buat jadwal pertamamu sekarang!",
                            fontSize = 13.sp,
                            color = Color(0xFF646A63),
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    // Card List Jadwal Pelajaran (FigCraft Node 2411)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        currentDaySchedules.forEachIndexed { index, item ->
                            // Warna Strip Sesuai Indeks (FigCraft: Sage, Warm Gold, Pine, Slate)
                            val stripColor = when (index % 4) {
                                0 -> Color(0xFF4F7266)
                                1 -> Color(0xFF8C7C59)
                                2 -> Color(0xFF386B60)
                                else -> Color(0xFF5B6B72)
                            }
                            val badgeBg = when (index % 4) {
                                0 -> Color(0xFFE8EFED)
                                1 -> Color(0xFFF4F2E8)
                                2 -> Color(0xFFE0EFEA)
                                else -> Color(0xFFEAEFF2)
                            }
                            val badgeText = when (index % 4) {
                                0 -> "Wajib"
                                1 -> "Wajib"
                                2 -> "Praktik"
                                else -> "Teori"
                            }
                            val badgeColor = when (index % 4) {
                                0 -> Color(0xFF2D5947)
                                1 -> Color(0xFF665633)
                                2 -> Color(0xFF1E5142)
                                else -> Color(0xFF384751)
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = androidx.compose.foundation.BorderStroke(1.dp, SchCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 6dp Vertical Color Strip (FigCraft Node 2412)
                                    Box(
                                        modifier = Modifier
                                            .width(6.dp)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(stripColor)
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    // Content Detail (FigCraft Node 2413 & 2414)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.subject,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = LoraFontFamily,
                                                color = Color(0xFF1C1B17)
                                            )

                                            // Badge Kategori (FigCraft Node 2415)
                                            Surface(
                                                color = badgeBg,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.padding(start = 6.dp)
                                            ) {
                                                Text(
                                                    text = badgeText,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Waktu, Ruangan, Guru
                                        val detailText = buildString {
                                            append("${item.startTime} - ${item.endTime}")
                                            if (item.room.isNotBlank()) append(" • Ruang ${item.room}")
                                            if (item.teacher.isNotBlank()) append(" • ${item.teacher}")
                                        }
                                        Text(
                                            text = detailText,
                                            fontSize = 12.sp,
                                            color = Color(0xFF726B5B)
                                        )
                                    }

                                    // Action Buttons: Edit & Delete
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onEditSchedule(item) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit",
                                                tint = SchHeaderGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { scheduleToDelete = item },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Hapus",
                                                tint = Color(0xFFD9534F),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Summary Note (FigCraft Node 2435)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Total ${currentDaySchedules.size} Jadwal Pelajaran • $selectedDay",
                            fontSize = 12.sp,
                            color = Color(0xFF7F7766),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                // ==========================================
                // KONTEN TAMPILAN 2: KALENDER BULANAN (Node 1071)
                // ==========================================

                // Month Header Navigator (FigCraft Node 1085: "‹ November 2026 ›")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { calendarMonthOffset-- },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Bulan Sebelumnya",
                            tint = SchDeepGreen
                        )
                    }

                    Text(
                        text = currentMonthName.replaceFirstChar { it.uppercase() },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = SchDeepGreen
                    )

                    IconButton(
                        onClick = { calendarMonthOffset++ },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Bulan Berikutnya",
                            tint = SchDeepGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Calendar Grid Card Box (FigCraft Node 1086: 350x270dp, #FFFFFF)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SchCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        // Day Headers: Sen, Sel, Rab, Kam, Jum, Sab, Min (FigCraft Node 1087-1093)
                        val dayHeaders = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            dayHeaders.forEach { h ->
                                Text(
                                    text = h,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchMutedText,
                                    modifier = Modifier.width(36.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Render 4-5 Minggu Tanggal
                        val cal = (calendarInstance.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                        }
                        // Calendar Sunday is 1, Monday is 2 ...
                        val firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday = 0, Sunday = 6
                        val maxDaysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

                        val currentYear = cal.get(Calendar.YEAR)
                        val currentMonth = cal.get(Calendar.MONTH) + 1

                        var dayCounter = 1
                        for (week in 0..5) {
                            if (dayCounter > maxDaysInMonth && week > 0) break

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (dayCol in 0..6) {
                                    if (week == 0 && dayCol < firstDayOfWeek) {
                                        // Ruang kosong awal bulan
                                        Box(modifier = Modifier.size(36.dp))
                                    } else if (dayCounter <= maxDaysInMonth) {
                                        val dayNum = dayCounter
                                        val thisDateStr = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth, dayNum)
                                        val isSelected = thisDateStr == selectedCalendarDate

                                        // Indikator Event Dots (Green = Pelajaran, Blue = Event Grup, Red = Deadline)
                                        val dayName = when (dayCol) {
                                            0 -> "senin"; 1 -> "selasa"; 2 -> "rabu"; 3 -> "kamis"; 4 -> "jumat"; 5 -> "sabtu"; else -> "minggu"
                                        }
                                        val hasLessons = dayName in lessonDaySet
                                        val hasEvents = thisDateStr in eventDateSet
                                        val hasDeadlines = thisDateStr in deadlineDateSet

                                        Column(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { selectedCalendarDate = thisDateStr },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(28.dp),
                                                shape = CircleShape,
                                                color = if (isSelected) SchPillActiveGreen else Color.Transparent
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) Color.White else Color(0xFF19211C)
                                                    )
                                                }
                                            }

                                            // Event Dots Row
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.height(4.dp)
                                            ) {
                                                if (hasLessons) {
                                                    Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(SchPillActiveGreen))
                                                }
                                                if (hasEvents) {
                                                    Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(SchBlueEvent))
                                                }
                                                if (hasDeadlines) {
                                                    Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(SchRedDeadline))
                                                }
                                            }
                                        }

                                        dayCounter++
                                    } else {
                                        Box(modifier = Modifier.size(36.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Agenda Section Header (FigCraft Node 1135: "Agenda [Date]" + "3 Jadwal")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Agenda $selectedDateDisplay",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = SchDeepGreen
                    )
                    Text(
                        text = "${agendaItems.size} Item",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SchMutedText
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Agenda List Cards (FigCraft Node 1137-1152)
                if (agendaItems.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SchCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Belum Ada Agenda",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchDeepGreen
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tidak ada jadwal pelajaran atau event pada tanggal ini.",
                                fontSize = 12.5.sp,
                                color = SchMutedText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TextButton(onClick = { onNavigateToAddEvent(selectedCalendarDate) }) {
                                Text("+ Tambah Event", color = SchHeaderGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        agendaItems.forEach { item ->
                            when (item) {
                                is CalendarAgendaItem.Lesson -> {
                                    // Agenda Card Pelajaran (Green Strip & Pelajaran Badge)
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, SchCardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(6.dp)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(SchPillActiveGreen)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.schedule.subject,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = LoraFontFamily,
                                                    color = SchDeepGreen
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = "${item.schedule.startTime} - ${item.schedule.endTime} • Ruang ${item.schedule.room.ifBlank { "Kelas" }}",
                                                    fontSize = 12.sp,
                                                    color = SchMutedText
                                                )
                                            }
                                            Surface(
                                                color = Color(0xFFDBE0D4),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Pelajaran",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SchPillActiveGreen,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                is CalendarAgendaItem.Event -> {
                                    // Agenda Card Event (Blue Strip & Event Grup Badge)
                                    val markerColor = runCatching { Color(android.graphics.Color.parseColor(item.event.marker)) }
                                        .getOrDefault(SchBlueEvent)

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, SchCardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(6.dp)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(markerColor)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.event.title,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = LoraFontFamily,
                                                    color = SchDeepGreen
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                val eventInfo = buildString {
                                                    append(item.timeText)
                                                    if (!item.event.groupName.isNullOrBlank()) {
                                                        append(" • ${item.event.groupName}")
                                                    }
                                                }
                                                Text(
                                                    text = eventInfo,
                                                    fontSize = 12.sp,
                                                    color = SchMutedText
                                                )
                                            }
                                            Surface(
                                                color = Color(0xFFE0EDFF),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (item.event.scope == "group") "Event Grup" else "Pribadi",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SchBlueEvent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                is CalendarAgendaItem.TaskDeadline -> {
                                    // Agenda Card Deadline Tugas (Red Strip & Tugas Badge)
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, SchCardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(6.dp)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(SchRedDeadline)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.taskTitle,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = LoraFontFamily,
                                                    color = SchDeepGreen
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = "${item.timeText} • ${item.subjectOrGroup}",
                                                    fontSize = 12.sp,
                                                    color = SchRedDeadline
                                                )
                                            }
                                            Surface(
                                                color = Color(0xFFFBE9E7),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Deadline",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SchRedDeadline,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
            }
        }

        // 4. FLOATING ACTION BUTTON (+) (FigCraft Node 538)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 92.dp)
                .size(56.dp)
                .clip(CircleShape)
                .clickable {
                    if (viewMode == ScheduleViewMode.MINGGUAN) {
                        onNavigateToAddSchedule()
                    } else {
                        onNavigateToAddEvent(selectedCalendarDate)
                    }
                },
            color = SchFabGreen,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah",
                    tint = Color(0xFF243B33),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // 5. BOTTOM NAVIGATION BAR DOCK (Tab Jadwal Aktif Sesuai FigCraft Node 2129)
        if (showBottomBar) {
            AppBottomNavigationBar(
                selectedTab = BottomNavTab.JADWAL,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToTasks = onNavigateToTasks,
                onNavigateToSchedule = { },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // DIALOG HAPUS JADWAL PELAJARAN
        if (scheduleToDelete != null) {
            AlertDialog(
                onDismissRequest = { scheduleToDelete = null },
                title = {
                    Text(
                        text = "Hapus Jadwal",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily
                    )
                },
                text = {
                    Text("Apakah kamu yakin ingin menghapus jadwal ${scheduleToDelete?.subject} (${scheduleToDelete?.startTime} - ${scheduleToDelete?.endTime}) pada hari ${scheduleToDelete?.day}?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteSchedule(scheduleToDelete!!.id)
                            scheduleToDelete = null
                        }
                    ) {
                        Text("Hapus", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { scheduleToDelete = null }) {
                        Text("Batal", color = Color(0xFF555555))
                    }
                }
            )
        }
    }
}
