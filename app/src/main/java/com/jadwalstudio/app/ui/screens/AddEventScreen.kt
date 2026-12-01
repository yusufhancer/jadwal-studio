package com.jadwalstudio.app.ui.screens

import com.jadwalstudio.app.R
import com.jadwalstudio.app.ui.components.ReminderPickerField
import com.jadwalstudio.app.ui.theme.LoraFontFamily
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Model Event Kalender sesuai PRD 1.5 Bagian 5c & 18
data class CalendarEventItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val scope: String = "personal", // "personal" atau "group"
    val groupId: String? = null,
    val groupName: String? = null,
    val eventDate: String, // "YYYY-MM-DD"
    val startTime: String, // "HH:mm"
    val endTime: String? = null,
    val marker: String = "#4E7266", // Hex color: Sage Green, Blue, Orange, Purple
    val notes: String? = null,
    val createdBy: String? = null,
    val reminderOffsetsMinutes: List<Int> = listOf(1440, 60)
)

// Pilihan Marker Warna sesuai FigCraft Node 1173
data class EventMarkerOption(
    val color: Color,
    val hex: String,
    val label: String
)

val EventMarkers = listOf(
    EventMarkerOption(Color(0xFF4E7266), "#4E7266", "Hijau Sage (Pribadi)"),
    EventMarkerOption(Color(0xFF498EE2), "#498EE2", "Biru (Event Grup)"),
    EventMarkerOption(Color(0xFFF29933), "#F29933", "Oranye (Penting)"),
    EventMarkerOption(Color(0xFFA566D8), "#A566D8", "Ungu (Kegiatan Khusus)")
)

/**
 * Screen Tambah Event - 100% Sesuai FigCraft Node 1173 & PRD 1.5 Bagian 5c
 */
@Composable
fun AddEventScreen(
    onNavigateBack: () -> Unit = {},
    availableGroups: List<Pair<String, String>> = emptyList(), // Pair(groupId, groupName)
    initialDate: String? = null, // "YYYY-MM-DD" jika dibuka dari tanggal kalender
    onSaveEvent: (CalendarEventItem) -> Unit = {}
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var title by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("group") } // Default FigCraft: Event Kelompok
    var selectedGroupId by remember { mutableStateOf(availableGroups.firstOrNull()?.first.orEmpty()) }
    var selectedGroupName by remember { mutableStateOf(availableGroups.firstOrNull()?.second.orEmpty()) }
    var groupDropdownExpanded by remember { mutableStateOf(false) }

    // Tanggal
    val initialCal = Calendar.getInstance().apply {
        if (!initialDate.isNullOrBlank()) {
            runCatching {
                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(initialDate)
                if (parsed != null) time = parsed
            }
        }
    }
    var eventDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(initialCal.time))
    }
    var eventDateDisplay by remember {
        mutableStateOf(SimpleDateFormat("dd MMMM yyyy (EEEE)", Locale("id", "ID")).format(initialCal.time))
    }

    // Jam Mulai & Selesai
    var startTime by remember { mutableStateOf("14:00") }
    var endTime by remember { mutableStateOf("15:30") }

    // Marker Warna (Default Biru Event Grup sesuai FigCraft Node 1200)
    var selectedMarkerHex by remember { mutableStateOf("#498EE2") }

    // Catatan & Pengingat Kustom
    var notes by remember { mutableStateOf("") }
    var reminderOffsets by remember { mutableStateOf(listOf(1440, 60)) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Date Picker Dialog
    fun showDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val chosen = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                eventDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(chosen.time)
                eventDateDisplay = SimpleDateFormat("dd MMMM yyyy (EEEE)", Locale("id", "ID")).format(chosen.time)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Time Picker Dialog
    fun showTimePicker(isStart: Boolean) {
        val parts = (if (isStart) startTime else endTime).split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 12
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val formatted = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                if (isStart) startTime = formatted else endTime = formatted
            },
            h,
            m,
            true
        ).show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F2EC))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header: Back button + Judul "Tambah Event" (FigCraft Node 1174)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF2E4841),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tambah Event",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841)
                )
            }

            // Error banner if any
            if (errorMessage != null) {
                Surface(
                    color = Color(0xFFFDE8E8),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFD9534F),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // FIELD 1: JUDUL EVENT * (FigCraft Node 1178)
            Text(
                text = "JUDUL EVENT *",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A877F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorMessage = null },
                placeholder = { Text("Contoh: Rapat Persiapan Bab 3", color = Color(0xFF9EABA4), fontSize = 14.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color(0xFF4E7266),
                    unfocusedBorderColor = Color(0xFFE5E0D3),
                    focusedTextColor = Color(0xFF19211C),
                    unfocusedTextColor = Color(0xFF19211C)
                )
            )

            Spacer(modifier = Modifier.height(18.dp))

            // FIELD 2: LINGKUP EVENT * (FigCraft Node 1181)
            Text(
                text = "LINGKUP EVENT *",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A877F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Chip Event Pribadi
                val isPersonal = scope == "personal"
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            scope = "personal"
                            selectedMarkerHex = "#4E7266" // Auto sage green
                        },
                    color = if (isPersonal) Color(0xFF4E7266) else Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = if (isPersonal) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isPersonal) "✓ Event Pribadi" else "Event Pribadi",
                            color = if (isPersonal) Color.White else Color(0xFF7A877F),
                            fontSize = 13.sp,
                            fontWeight = if (isPersonal) FontWeight.Bold else FontWeight.SemiBold
                        )
                    }
                }

                // Chip Event Kelompok
                val isGroup = scope == "group"
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            scope = "group"
                            selectedMarkerHex = "#498EE2" // Auto blue marker
                        },
                    color = if (isGroup) Color(0xFF4E7266) else Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = if (isGroup) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isGroup) "✓ Event Kelompok" else "Event Kelompok",
                            color = if (isGroup) Color.White else Color(0xFF7A877F),
                            fontSize = 13.sp,
                            fontWeight = if (isGroup) FontWeight.Bold else FontWeight.SemiBold
                        )
                    }
                }
            }

            // FIELD 3: KELOMPOK TERKAIT * (FigCraft Node 1186, Muncul saat Event Kelompok)
            if (scope == "group") {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "KELOMPOK TERKAIT *",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7A877F),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { groupDropdownExpanded = true },
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = null,
                                    tint = Color(0xFF4E7266),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = selectedGroupName.ifBlank { "Pilih kelompok terkait" },
                                    color = if (selectedGroupName.isNotBlank()) Color(0xFF19211C) else Color(0xFF9EABA4),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF7A877F)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = groupDropdownExpanded,
                        onDismissRequest = { groupDropdownExpanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        if (availableGroups.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Belum ada kelompok", color = Color(0xFF7A877F)) },
                                onClick = { groupDropdownExpanded = false }
                            )
                        } else {
                            availableGroups.forEach { (gid, gname) ->
                                DropdownMenuItem(
                                    text = { Text(gname, color = Color(0xFF19211C), fontWeight = FontWeight.Medium) },
                                    onClick = {
                                        selectedGroupId = gid
                                        selectedGroupName = gname
                                        groupDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // FIELD 4: TANGGAL EVENT * (FigCraft Node 1189)
            Text(
                text = "TANGGAL EVENT *",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A877F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker() },
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = Color(0xFF4E7266),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = eventDateDisplay,
                        color = Color(0xFF19211C),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // FIELD 5: WAKTU MULAI & SELESAI * (FigCraft Node 1192)
            Text(
                text = "WAKTU MULAI & SELESAI *",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A877F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Jam Mulai
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showTimePicker(isStart = true) },
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = Color(0xFF4E7266),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Mulai", fontSize = 10.sp, color = Color(0xFF7A877F))
                            Text(startTime, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2D473F))
                        }
                    }
                }

                // Jam Selesai
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showTimePicker(isStart = false) },
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = Color(0xFF4E7266),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Selesai", fontSize = 10.sp, color = Color(0xFF7A877F))
                            Text(endTime, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2D473F))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // FIELD 6: PENANDA WARNA KALENDER * (FigCraft Node 1197)
            Text(
                text = "PENANDA WARNA KALENDER *",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A877F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                EventMarkers.forEach { marker ->
                    val isSelected = selectedMarkerHex.equals(marker.hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(marker.color)
                            .clickable { selectedMarkerHex = marker.hex }
                            .then(
                                if (isSelected) Modifier.border(3.dp, Color.White, CircleShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                val currentLabel = EventMarkers.firstOrNull { it.hex.equals(selectedMarkerHex, ignoreCase = true) }?.label ?: ""
                Text(
                    text = currentLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF498EE2)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // FIELD 7: CATATAN EVENT (OPSIONAL) (FigCraft Node 1204)
            Text(
                text = "CATATAN EVENT (OPSIONAL)",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A877F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = {
                    Text(
                        "Membahas pembagian modul arsitektur Supabase Cloud dan finalisasi dokumen laporan...",
                        color = Color(0xFF9EABA4),
                        fontSize = 13.5.sp
                    )
                },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color(0xFF4E7266),
                    unfocusedBorderColor = Color(0xFFE5E0D3),
                    focusedTextColor = Color(0xFF19211C),
                    unfocusedTextColor = Color(0xFF19211C)
                )
            )

            Spacer(modifier = Modifier.height(18.dp))

            ReminderPickerField(
                selectedOffsetsMinutes = reminderOffsets,
                onOffsetsChange = { reminderOffsets = it },
                title = "INGATKAN SAYA SEBELUM EVENT *"
            )

            Spacer(modifier = Modifier.height(22.dp))

            // SUBMIT BUTTON (FigCraft Node 1207: "SIMPAN EVENT")
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMessage = "Judul event wajib diisi."
                        return@Button
                    }
                    if (scope == "group" && selectedGroupId.isBlank()) {
                        errorMessage = "Pilih kelompok terkait untuk event kelompok."
                        return@Button
                    }
                    onSaveEvent(
                        CalendarEventItem(
                            title = title.trim(),
                            scope = scope,
                            groupId = if (scope == "group") selectedGroupId else null,
                            groupName = if (scope == "group") selectedGroupName else null,
                            eventDate = eventDate,
                            startTime = startTime,
                            endTime = endTime.takeIf { it.isNotBlank() },
                            marker = selectedMarkerHex,
                            notes = notes.trim().takeIf { it.isNotBlank() },
                            reminderOffsetsMinutes = reminderOffsets
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Event,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SIMPAN EVENT",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
