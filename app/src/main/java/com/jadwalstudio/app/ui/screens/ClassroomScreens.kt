package com.jadwalstudio.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jadwalstudio.app.data.validateAnySubmissionFile
import com.jadwalstudio.app.ui.components.AppBottomNavigationBar
import com.jadwalstudio.app.ui.components.AppHeader
import com.jadwalstudio.app.ui.components.BottomNavTab
import com.jadwalstudio.app.ui.components.ReminderPickerField
import com.jadwalstudio.app.ui.theme.LoraFontFamily
import com.jadwalstudio.app.utils.TaskDateUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ClassroomAttachmentItem(
    val name: String,
    val url: String,
    val mime: String = "application/octet-stream",
    val sizeBytes: Long = 0L
)

data class ClassroomSubmissionItem(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentNis: String = "",
    val studentClass: String = "",
    val submissionName: String = "",
    val notes: String = "",
    val fileName: String = "",
    val fileUrl: String = "",
    val fileMime: String = "application/octet-stream",
    val fileSizeBytes: Long = 0L,
    val editCount: Int = 0,
    val submittedAt: String = "",
    val updatedAt: String = ""
)

data class ClassroomTaskItem(
    val id: String,
    val classroomId: String,
    val title: String,
    val description: String = "",
    val notes: String = "",
    val deadline: String = "",
    val reminderOffsetsMinutes: List<Int> = listOf(4320, 1440, 60),
    val attachments: List<ClassroomAttachmentItem> = emptyList(),
    val submissionCount: Int = 0,
    val mySubmission: ClassroomSubmissionItem? = null,
    val submissions: List<ClassroomSubmissionItem> = emptyList()
)

data class ClassroomMemberItem(
    val id: String,
    val name: String,
    val nis: String = "",
    val className: String = ""
)

data class ClassroomItem(
    val id: String,
    val teacherId: String,
    val teacherName: String,
    val name: String,
    val subjectName: String = "",
    val description: String = "",
    val inviteCode: String = "",
    val memberCount: Int = 0,
    val members: List<ClassroomMemberItem> = emptyList(),
    val tasks: List<ClassroomTaskItem> = emptyList()
)

private val ClsBg = Color(0xFFF5F3ED)
private val ClsGreen = Color(0xFF4F7366)
private val ClsDark = Color(0xFF2E4841)
private val ClsBorder = Color(0xFFE5E0D3)

private fun formatFileSizeLabel(bytes: Long): String = when {
    bytes <= 0L -> ""
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

private fun formatSubmissionTimestamp(isoRaw: String): String {
    if (isoRaw.isBlank()) return ""
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss"
    )
    for (p in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(p, Locale.US).apply {
                if (!p.endsWith("XXX")) timeZone = TimeZone.getTimeZone("UTC")
            }.parse(isoRaw.trim())
        }.getOrNull()
        if (parsed != null) {
            return SimpleDateFormat("d MMM yyyy • HH:mm", Locale("id", "ID")).format(parsed)
        }
    }
    return isoRaw.take(16).replace("T", " ")
}

@Composable
fun TeacherDashboardScreen(
    teacherName: String,
    identityNumber: String,
    subjectInfo: String,
    classrooms: List<ClassroomItem>,
    schedules: List<ScheduleItem>,
    onCreateClassroom: (name: String, subject: String, description: String) -> Unit,
    onOpenClassroom: (String) -> Unit,
    onNavigateToClasses: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onLogout: () -> Unit,
    showBottomBar: Boolean = true
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val totalTasks = remember(classrooms) { classrooms.sumOf { it.tasks.size } }
    val totalSubmissions = remember(classrooms) { classrooms.sumOf { cls -> cls.tasks.sumOf { it.submissionCount } } }

    Box(modifier = Modifier.fillMaxSize().background(ClsBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(onLogout = onLogout)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .padding(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = ClsDark
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "MODE PENGAJAR",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Halo, ${teacherName.ifBlank { "Bapak/Ibu Guru" }}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = LoraFontFamily,
                            color = Color.White
                        )
                        val infoLine = buildList {
                            if (identityNumber.isNotBlank()) add("NIP $identityNumber")
                            if (subjectInfo.isNotBlank()) add(subjectInfo)
                        }.joinToString(" • ")
                        if (infoLine.isNotBlank()) {
                            Text(
                                text = infoLine,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ClsDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Buat Kelas Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBoxCard("Kelas Aktif", classrooms.size.toString(), Modifier.weight(1f))
                    StatBoxCard("Total Tugas", totalTasks.toString(), Modifier.weight(1f))
                    StatBoxCard("Pengumpulan", totalSubmissions.toString(), Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kelas yang Diajar",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = ClsDark
                    )
                    Text(
                        text = "Kelola ›",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClsGreen,
                        modifier = Modifier.clickable { onNavigateToClasses() }
                    )
                }

                if (classrooms.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ClsBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Belum Ada Kelas", fontWeight = FontWeight.Bold, color = ClsDark, fontSize = 15.sp)
                            Text(
                                "Buat kelas untuk membagikan tugas, materi PDF, dan link undangan ke siswa.",
                                fontSize = 12.sp,
                                color = Color(0xFF6B706B)
                            )
                        }
                    }
                } else {
                    classrooms.take(4).forEach { cls ->
                        ClassroomSummaryCard(classroom = cls, isTeacher = true, onClick = { onOpenClassroom(cls.id) })
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jadwal Mengajar (${schedules.size})",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = ClsDark
                    )
                    Text(
                        text = "Buka Jadwal ›",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClsGreen,
                        modifier = Modifier.clickable { onNavigateToSchedule() }
                    )
                }
                if (schedules.isEmpty()) {
                    Text("Belum ada jadwal mengajar. Buka tab Jadwal untuk sinkron jadwal SMKN 8.", fontSize = 12.5.sp, color = Color(0xFF6B706B))
                } else {
                    schedules.take(3).forEach { sc ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, ClsBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sc.subject, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = ClsDark)
                                    Text(
                                        listOfNotNull(sc.day, "${sc.startTime}-${sc.endTime}", sc.room.takeIf { it.isNotBlank() }, sc.teacher.takeIf { it.isNotBlank() }).joinToString(" • "),
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF5C5648)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showBottomBar) {
            AppBottomNavigationBar(
                selectedTab = BottomNavTab.DASHBOARD,
                onNavigateToDashboard = {},
                onNavigateToTasks = onNavigateToClasses,
                onNavigateToSchedule = onNavigateToSchedule,
                isTeacher = true,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showCreateDialog) {
        CreateClassroomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, subj, desc ->
                showCreateDialog = false
                onCreateClassroom(name, subj, desc)
            }
        )
    }
}

@Composable
fun TeacherClassesScreen(
    classrooms: List<ClassroomItem>,
    onCreateClassroom: (name: String, subject: String, description: String) -> Unit,
    onOpenClassroom: (String) -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onLogout: () -> Unit,
    showBottomBar: Boolean = true
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(ClsBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(onLogout = onLogout)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .padding(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Daftar Kelas (${classrooms.size})",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = ClsDark
                )

                if (classrooms.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ClsBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Belum Ada Kelas", fontWeight = FontWeight.Bold, color = ClsDark, fontSize = 16.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tekan tombol + di kanan bawah untuk membuat kelas baru seperti MTK XI DKV atau PPLG.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF6B706B)
                            )
                        }
                    }
                } else {
                    classrooms.forEach { cls ->
                        ClassroomSummaryCard(classroom = cls, isTeacher = true, onClick = { onOpenClassroom(cls.id) })
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = ClsGreen,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 92.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Buat Kelas Baru")
        }

        if (showBottomBar) {
            AppBottomNavigationBar(
                selectedTab = BottomNavTab.TUGAS,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToTasks = {},
                onNavigateToSchedule = onNavigateToSchedule,
                isTeacher = true,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showCreateDialog) {
        CreateClassroomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, subj, desc ->
                showCreateDialog = false
                onCreateClassroom(name, subj, desc)
            }
        )
    }
}

@Composable
fun ClassroomSummaryCard(
    classroom: ClassroomItem,
    isTeacher: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClsBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFE8EFEA)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = ClsDark, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = classroom.name,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = ClsDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = buildList {
                    if (classroom.subjectName.isNotBlank()) add(classroom.subjectName)
                    if (!isTeacher) add("Pengajar: ${classroom.teacherName}")
                    add("${classroom.memberCount} siswa")
                    add("${classroom.tasks.size} tugas")
                }.joinToString(" • ")
                Text(
                    text = sub,
                    fontSize = 11.5.sp,
                    color = Color(0xFF5C5648),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ClsGreen)
        }
    }
}

@Composable
fun ClassroomDetailScreen(
    classroom: ClassroomItem,
    isTeacher: Boolean,
    onBack: () -> Unit,
    onCreateTask: () -> Unit,
    onOpenTask: (ClassroomTaskItem) -> Unit,
    onDeleteClassroom: () -> Unit,
    onShowMessage: (String) -> Unit,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    var showMembers by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val shareLink = "jadwalstudio://class/${classroom.inviteCode}"

    Box(modifier = Modifier.fillMaxSize().background(ClsBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = ClsDark)
                    }
                    Text(
                        text = classroom.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = ClsDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang Kelas", tint = ClsGreen)
                    }
                    if (isTeacher) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus Kelas", tint = Color(0xFFD9534F))
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ClsBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (classroom.subjectName.isNotBlank()) {
                        Surface(color = Color(0xFFE8EFEA), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = classroom.subjectName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ClsDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Pengajar: ${classroom.teacherName}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ClsDark
                    )
                    if (classroom.description.isNotBlank()) {
                        Text(text = classroom.description, fontSize = 12.5.sp, color = Color(0xFF5C5648))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showMembers = !showMembers },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ClsBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = ClsDark, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${classroom.memberCount} Siswa", fontSize = 12.sp, color = ClsDark)
                        }
                        if (isTeacher) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Link Kelas", shareLink))
                                    onShowMessage("Link kelas $shareLink disalin!")
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ClsGreen),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(classroom.inviteCode, fontSize = 12.sp, color = ClsGreen, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Gabung ke kelas ${classroom.name} di JadwalStudio:\nKode: ${classroom.inviteCode}\nLink: $shareLink"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(send, "Bagikan Link Kelas"))
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Bagikan", tint = ClsGreen)
                            }
                        }
                    }

                    if (showMembers && classroom.members.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ClsBorder)
                        classroom.members.forEach { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(m.name, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = ClsDark, modifier = Modifier.weight(1f))
                                Text(
                                    listOfNotNull(m.className.takeIf { it.isNotBlank() }, m.nis.takeIf { it.isNotBlank() }?.let { "NIS $it" }).joinToString(" • "),
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF6B706B)
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Daftar Tugas Kelas (${classroom.tasks.size})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LoraFontFamily,
                color = ClsDark
            )

            if (classroom.tasks.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ClsBorder)
                ) {
                    Text(
                        text = if (isTeacher) "Belum ada tugas. Tekan + untuk membuat tugas baru di kelas ini." else "Belum ada tugas yang diberikan pengajar.",
                        fontSize = 13.sp,
                        color = Color(0xFF6B706B),
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                classroom.tasks.forEach { task ->
                    val overdue = TaskDateUtils.isOverdue(task.deadline, completed = false)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenTask(task) },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ClsBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = task.title,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LoraFontFamily,
                                    color = ClsDark
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (overdue) Color(0xFFB91C1C) else Color(0xFF5C5648),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = TaskDateUtils.formatDeadlineBadge(task.deadline),
                                        fontSize = 11.5.sp,
                                        color = if (overdue) Color(0xFFB91C1C) else Color(0xFF5C5648),
                                        fontWeight = if (overdue) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                if (task.attachments.isNotEmpty()) {
                                    Text(
                                        text = "${task.attachments.size} file lampiran guru",
                                        fontSize = 11.sp,
                                        color = ClsGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            if (isTeacher) {
                                Surface(color = Color(0xFFE8EFEA), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "${task.submissionCount}/${classroom.memberCount} kumpul",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ClsDark,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            } else {
                                val (bg, fg, label) = when {
                                    task.mySubmission != null -> Triple(Color(0xFFCEE7D0), Color(0xFF2E5C34), "Terkumpul")
                                    overdue -> Triple(Color(0xFFFDECEC), Color(0xFFB91C1C), "Ditutup")
                                    else -> Triple(Color(0xFFFEF4E5), Color(0xFFB45309), "Belum Kumpul")
                                }
                                Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isTeacher) {
            FloatingActionButton(
                onClick = onCreateTask,
                containerColor = ClsGreen,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(20.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Tugas Kelas")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus kelas ini?") },
            text = { Text("Seluruh tugas dan pengumpulan siswa di kelas '${classroom.name}' akan terhapus permanen.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteClassroom() }) {
                    Text("Hapus", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun CreateClassroomTaskScreen(
    classroomName: String,
    onBack: () -> Unit,
    onSubmitTask: suspend (
        title: String,
        description: String,
        notes: String,
        deadline: String,
        reminderOffsets: List<Int>,
        attachmentUris: List<Uri>
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var deadline by rememberSaveable { mutableStateOf(TaskDateUtils.combineDateAndTime("3 Hari", "23:59")) }
    var reminderOffsets by remember { mutableStateOf(listOf(4320, 1440, 60)) }
    var queuedFiles by remember { mutableStateOf<List<Pair<Uri, String>>>(emptyList()) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { validateAnySubmissionFile(context, uri, 25L * 1024 * 1024) }
                    .onSuccess { (name, _, size) ->
                        fileError = null
                        if (queuedFiles.none { it.first == uri }) {
                            queuedFiles = queuedFiles + (uri to "$name (${formatFileSizeLabel(size)})")
                        }
                    }
                    .onFailure { fileError = it.message ?: "File tidak valid." }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ClsBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, enabled = !saving) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = ClsDark)
                }
                Column {
                    Text(
                        text = "Tambah Tugas Kelas",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = ClsDark
                    )
                    Text(text = classroomName, fontSize = 12.sp, color = Color(0xFF5C5648))
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Judul Tugas *") },
                placeholder = { Text("Misal: Tugas Bunga & Diskon 1") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

            TaskDeadlinePickerField(deadline = deadline, onDeadlineChange = { deadline = it })

            ReminderPickerField(
                selectedOffsetsMinutes = reminderOffsets,
                onOffsetsChange = { reminderOffsets = it },
                title = "Ingatkan Siswa Dalam..."
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Deskripsi / Instruksi Tugas") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Tambahan (Opsional)") },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ClsBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Lampiran Soal / Petunjuk (Maks. 25 MB)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClsDark
                    )
                    queuedFiles.forEach { (uri, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE8EFEA))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, fontSize = 12.sp, color = ClsDark, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(
                                onClick = { queuedFiles = queuedFiles.filterNot { it.first == uri } },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus", tint = Color(0xFFB91C1C), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (!fileError.isNullOrBlank()) {
                        Text(fileError!!, fontSize = 11.5.sp, color = Color(0xFFB91C1C))
                    }
                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        enabled = !saving,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ClsGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pilih File Soal / Dokumen", color = ClsGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Button(
                onClick = {
                    if (title.isBlank()) {
                        fileError = "Judul tugas wajib diisi."
                        return@Button
                    }
                    saving = true
                    scope.launch {
                        runCatching {
                            onSubmitTask(title, description, notes, deadline, reminderOffsets, queuedFiles.map { it.first })
                        }.onFailure {
                            fileError = it.message ?: "Gagal menyimpan tugas kelas."
                            saving = false
                        }
                    }
                },
                enabled = !saving,
                colors = ButtonDefaults.buttonColors(containerColor = ClsGreen, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Mengunggah...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Bagikan Tugas ke Kelas", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ClassroomTaskDetailScreen(
    classroom: ClassroomItem,
    task: ClassroomTaskItem,
    isTeacher: Boolean,
    onBack: () -> Unit,
    onDeleteTask: () -> Unit,
    onOpenRemoteFile: (url: String, fileName: String, mime: String) -> Unit,
    onSubmitStudentWork: suspend (submissionName: String, notes: String, fileUri: Uri?, isEdit: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val overdue = TaskDateUtils.isOverdue(task.deadline, completed = false)
    val mySub = task.mySubmission
    val editsRemaining = (3 - (mySub?.editCount ?: 0)).coerceAtLeast(0)

    var confirmDelete by remember { mutableStateOf(false) }
    var isEditing by remember(task.id, mySub?.editCount) { mutableStateOf(mySub == null) }
    var submissionName by rememberSaveable(task.id, mySub?.id) { mutableStateOf(mySub?.submissionName ?: "") }
    var submissionNotes by rememberSaveable(task.id, mySub?.id) { mutableStateOf(mySub?.notes ?: "") }
    var pickedUri by remember(task.id) { mutableStateOf<Uri?>(null) }
    var pickedFileLabel by remember(task.id) { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var uploading by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { validateAnySubmissionFile(context, uri, 25L * 1024 * 1024) }
                    .onSuccess { (name, _, size) ->
                        errorMsg = null
                        pickedUri = uri
                        pickedFileLabel = "$name (${formatFileSizeLabel(size)})"
                    }
                    .onFailure { errorMsg = it.message ?: "File tidak valid." }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ClsBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, enabled = !uploading) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = ClsDark)
                    }
                    Text(
                        text = "Detail Tugas Kelas",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = ClsDark
                    )
                }
                if (isTeacher) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus Tugas", tint = Color(0xFFD9534F))
                    }
                }
            }

            // Task Info Card (View-Only for students)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ClsBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = Color(0xFFE8EFEA), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "${classroom.name}${if (classroom.subjectName.isNotBlank()) " • ${classroom.subjectName}" else ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ClsDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = task.title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = ClsDark
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (overdue) Color(0xFFB91C1C) else Color(0xFF5C5648),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = TaskDateUtils.formatDeadlineBadge(task.deadline),
                            fontSize = 12.5.sp,
                            color = if (overdue) Color(0xFFB91C1C) else Color(0xFF5C5648),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (task.description.isNotBlank()) {
                        HorizontalDivider(color = ClsBorder)
                        Text("Deskripsi Tugas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ClsDark)
                        Text(task.description, fontSize = 13.sp, color = Color(0xFF2D312E))
                    }
                    if (task.notes.isNotBlank()) {
                        Text("Catatan Guru", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ClsDark)
                        Text(task.notes, fontSize = 12.5.sp, color = Color(0xFF5C5648))
                    }
                }
            }

            if (task.attachments.isNotEmpty()) {
                Text("Lampiran dari Pengajar", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ClsDark)
                task.attachments.forEach { att ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenRemoteFile(att.url, att.name, att.mime) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE8EFEA),
                        border = BorderStroke(1.dp, Color(0xFFC5D8CD))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = ClsDark, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(att.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ClsDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sz = formatFileSizeLabel(att.sizeBytes)
                                    if (sz.isNotBlank()) Text(sz, fontSize = 11.sp, color = Color(0xFF5C5648))
                                }
                            }
                            Icon(Icons.Default.Download, contentDescription = "Buka/Unduh", tint = ClsGreen)
                        }
                    }
                }
            }

            if (isTeacher) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ClsDark
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Rekap Pengumpulan Siswa", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                            Text(
                                "${task.submissions.size} dari ${classroom.memberCount} siswa mengumpulkan",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                if (task.submissions.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ClsBorder)
                    ) {
                        Text(
                            "Belum ada siswa yang mengumpulkan tugas ini.",
                            fontSize = 13.sp,
                            color = Color(0xFF6B706B),
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    task.submissions.forEach { sub ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, ClsBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub.studentName, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = ClsDark)
                                        Text(
                                            listOfNotNull(
                                                sub.studentClass.takeIf { it.isNotBlank() },
                                                sub.studentNis.takeIf { it.isNotBlank() }?.let { "NIS $it" }
                                            ).joinToString(" • "),
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF5C5648)
                                        )
                                    }
                                    Surface(color = Color(0xFFE8EFEA), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = "Ubah ${sub.editCount}/3",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ClsDark,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text("Nama Tugas: ${sub.submissionName}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1F2925))
                                if (sub.notes.isNotBlank()) {
                                    Text("Catatan: ${sub.notes}", fontSize = 12.sp, color = Color(0xFF5C5648))
                                }
                                Text(
                                    text = "Dikumpulkan: ${formatSubmissionTimestamp(sub.updatedAt.ifBlank { sub.submittedAt })}",
                                    fontSize = 11.5.sp,
                                    color = ClsGreen,
                                    fontWeight = FontWeight.Medium
                                )
                                OutlinedButton(
                                    onClick = { onOpenRemoteFile(sub.fileUrl, sub.fileName, sub.fileMime) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ClsGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Unduh ${sub.fileName} (${formatFileSizeLabel(sub.fileSizeBytes)})",
                                        color = ClsGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Student Submission View
                if (mySub != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFE8EFEA),
                        border = BorderStroke(1.dp, Color(0xFFC5D8CD))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tugas Sudah Dikumpulkan", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ClsDark)
                            }
                            Text("Nama: ${mySub.submissionName}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ClsDark)
                            if (mySub.notes.isNotBlank()) {
                                Text("Catatan: ${mySub.notes}", fontSize = 12.sp, color = Color(0xFF5C5648))
                            }
                            Text(
                                "Waktu Kumpul: ${formatSubmissionTimestamp(mySub.updatedAt.ifBlank { mySub.submittedAt })}",
                                fontSize = 12.sp,
                                color = ClsDark
                            )
                            Text(
                                "Kesempatan ubah tersisa: $editsRemaining dari 3 kali",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4F7366)
                            )
                            OutlinedButton(
                                onClick = { onOpenRemoteFile(mySub.fileUrl, mySub.fileName, mySub.fileMime) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ClsGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lihat File (${mySub.fileName})", color = ClsGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (overdue) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFDECEC),
                        border = BorderStroke(1.dp, Color(0xFFF5B7B1))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFB91C1C), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Waktu pengumpulan sudah lewat. Upload atau perubahan tugas telah dikunci.",
                                fontSize = 12.5.sp,
                                color = Color(0xFFB91C1C),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else if (mySub != null && editsRemaining <= 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFEF4E5),
                        border = BorderStroke(1.dp, Color(0xFFF0D49B))
                    ) {
                        Text(
                            "Batas maksimal perubahan tugas (3 kali) telah tercapai.",
                            fontSize = 12.5.sp,
                            color = Color(0xFFB45309),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else if (mySub != null && !isEditing) {
                    OutlinedButton(
                        onClick = { isEditing = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ClsGreen),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ubah Pengumpulan (Sisa ${editsRemaining}x)", color = ClsGreen, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ClsBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (mySub == null) "Kumpulkan Tugas Anda" else "Ubah Pengumpulan Tugas (Sisa ${editsRemaining}x)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = ClsDark
                            )
                            OutlinedTextField(
                                value = submissionName,
                                onValueChange = { submissionName = it },
                                label = { Text("Nama Pengumpulan / Judul File *") },
                                placeholder = { Text("Wajib diisi, misal: Tugas Statistika 1 - Wahyu") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = submissionNotes,
                                onValueChange = { submissionNotes = it },
                                label = { Text("Catatan (Opsional)") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = { filePicker.launch(arrayOf("*/*")) },
                                enabled = !uploading,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ClsGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = ClsGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = pickedFileLabel.ifBlank {
                                        if (mySub != null) "Ganti File (Opsional • Saat ini: ${mySub.fileName})"
                                        else "Pilih File Apa Saja (Dokumen, Foto, Video, Audio • Maks 25 MB)"
                                    },
                                    color = ClsGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!errorMsg.isNullOrBlank()) {
                                Text(errorMsg!!, fontSize = 12.sp, color = Color(0xFFB91C1C))
                            }
                            Button(
                                onClick = {
                                    val u = pickedUri
                                    if (submissionName.isBlank()) {
                                        errorMsg = "Nama pengumpulan wajib diisi."
                                        return@Button
                                    }
                                    if (u == null && mySub == null) {
                                        errorMsg = "Pilih file yang akan dikumpulkan terlebih dahulu."
                                        return@Button
                                    }
                                    errorMsg = null
                                    uploading = true
                                    scope.launch {
                                        runCatching {
                                            onSubmitStudentWork(submissionName, submissionNotes, u, mySub != null)
                                        }.onSuccess {
                                            uploading = false
                                            isEditing = false
                                            pickedUri = null
                                            pickedFileLabel = ""
                                        }.onFailure {
                                            errorMsg = it.message ?: "Gagal mengirim tugas."
                                            uploading = false
                                        }
                                    }
                                },
                                enabled = !uploading,
                                colors = ButtonDefaults.buttonColors(containerColor = ClsGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                if (uploading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Mengunggah File...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text(if (mySub == null) "Kirim Tugas Sekarang" else "Simpan Perubahan", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (mySub != null && isEditing && !uploading) {
                                TextButton(
                                    onClick = {
                                        isEditing = false
                                        pickedUri = null
                                        pickedFileLabel = ""
                                        errorMsg = null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Batal", color = Color(0xFF5C5648), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus tugas kelas?") },
            text = { Text("Tugas beserta seluruh pengumpulan siswa akan dihapus.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteTask() }) {
                    Text("Hapus", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun StatBoxCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClsBorder)
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ClsDark)
            Text(label, fontSize = 11.sp, color = Color(0xFF6B706B))
        }
    }
}

@Composable
fun CreateClassroomDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, subject: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Kelas Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kelas *") },
                    placeholder = { Text("Misal: MTK XI DKV 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mata Pelajaran") },
                    placeholder = { Text("Misal: Matematika") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi (Opsional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name.trim(), subject.trim(), description.trim()) }
            ) {
                Text("Buat Kelas", color = ClsGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun JoinClassroomDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gabung Kelas Pengajar") },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Kode atau Link Kelas") },
                placeholder = { Text("Contoh: CLSA1B2C3 atau jadwalstudio://class/...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = code.isNotBlank(),
                onClick = { onJoin(code.trim()) }
            ) {
                Text("Gabung", color = ClsGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
