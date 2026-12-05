package com.jadwalstudio.app.ui.screens

import com.jadwalstudio.app.ui.theme.LoraFontFamily
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.jadwalstudio.app.ui.components.AppBottomNavigationBar
import com.jadwalstudio.app.ui.components.AppHeader
import com.jadwalstudio.app.ui.components.BottomNavTab
import com.jadwalstudio.app.utils.TaskDateUtils
import com.jadwalstudio.app.utils.TaskProgressUtils
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jadwalstudio.app.R

// Palet Warna Sesuai Desain Figma Halaman Tugas
val TaskBgCream = Color(0xFFF5F3ED)
val TaskHeaderGreen = Color(0xFF4F7366)
val TaskTitleDark = Color(0xFF2E4841)
val TaskChipActiveBg = Color(0xFF2D463E)
val TaskChipInactiveBg = Color(0xFFEDE8DF)
val TaskChipInactiveText = Color(0xFF444444)
val TaskFabGreen = Color(0xFF739387)
val TaskBottomBarBg = Color(0xFFF0ECE5)
val TaskBottomBarBorder = Color(0xFFDFD9CE)

data class TaskModel(
    val id: String,
    val title: String,
    val subject: String,
    val isGroup: Boolean,
    val dueText: String,
    val isUrgent: Boolean = false
)

@Composable
fun TaskScreen(
    tasks: List<SubjectTaskItem> = emptyList(),
    groups: List<Pair<String, String>> = emptyList(),
    onOpenGroup: (String) -> Unit = {},
    subjectList: androidx.compose.runtime.snapshots.SnapshotStateList<String> = remember { mutableStateListOf() },
    onDeleteSubject: (String) -> Unit = {},
    onAddSubject: (String, () -> Unit) -> Unit = { _, _ -> },
    onOpenTask: (String) -> Unit = {},
    onJoinGroupWithCode: (String, () -> Unit) -> Unit = { _, _ -> },
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToSchedule: () -> Unit = {},
    onNavigateToSubjectDetail: (String) -> Unit = {},
    onNavigateToGroupDetail: () -> Unit = {},
    onNavigateToAddTaskChoice: () -> Unit = {},
    onDownloadAttachment: ((SubjectTaskItem) -> Unit)? = null,
    onLogout: () -> Unit = {},
    showBottomBar: Boolean = true,
    classrooms: List<ClassroomItem> = emptyList(),
    onOpenClassroom: (String) -> Unit = {},
    onOpenClassroomTask: (classroomId: String, taskId: String) -> Unit = { _, _ -> },
    onJoinClassroomWithCode: (String, () -> Unit) -> Unit = { _, _ -> }
) {
    // 0 = Semua, 1 = Tugas Individu, 2 = Tugas Kelompok, 3 = Kelas Guru
    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    var showAddSubjectDialog by rememberSaveable { mutableStateOf(false) }
    var showJoinGroupDialog by rememberSaveable { mutableStateOf(false) }
    var showJoinClassDialog by rememberSaveable { mutableStateOf(false) }
    var subjectToDelete by remember { mutableStateOf<String?>(null) }
    var selectedTaskForPreview by remember { mutableStateOf<SubjectTaskItem?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TaskBgCream)
    ) {
        // Header dipinned di atas + konten di bawahnya agar overscroll tidak memunculkan celah putih
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header Lengkung Hijau Sage (Logo Asli 64dp)
            AppHeader(onLogout = onLogout)

            // Konten Utama
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 14.dp, bottom = 164.dp)
            ) {
                // 2. Judul "Tugas" (Font Lora / Serif)
            Text(
                text = "Tugas",
                color = TaskTitleDark,
                fontSize = 22.sp,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Filter Chips Pill: Semua, Tugas Individu, Tugas Klompok (Berfungsi Penuh)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TaskFilterChip(
                    text = "Semua",
                    isSelected = selectedFilterIndex == 0,
                    onClick = { selectedFilterIndex = 0 }
                )
                TaskFilterChip(
                    text = "Tugas Individu",
                    isSelected = selectedFilterIndex == 1,
                    onClick = { selectedFilterIndex = 1 }
                )
                TaskFilterChip(
                    text = "Tugas Kelompok",
                    isSelected = selectedFilterIndex == 2,
                    onClick = { selectedFilterIndex = 2 }
                )
                TaskFilterChip(
                    text = "Kelas Guru",
                    isSelected = selectedFilterIndex == 3,
                    onClick = { selectedFilterIndex = 3 }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Filter Tugas berdasarkan tab terpilih, otomatis terurut sisa waktu terdekat
            val filterEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
            val subjectCounts = remember(tasks) {
                tasks.filter { !it.isGroup && !it.completed }.groupingBy { it.subject.lowercase() }.eachCount()
            }
            val groupTaskCounts = remember(tasks) {
                tasks.mapNotNull { it.groupId }.groupingBy { it }.eachCount()
            }
            val filterIdx = selectedFilterIndex
            run {
            val filteredTasks = remember(tasks, filterIdx) {
                val base = when (filterIdx) {
                    1 -> tasks.filter { !it.isGroup }
                    2 -> tasks.filter { it.isGroup }
                    else -> tasks
                }
                TaskDateUtils.sortTasksByPriorityAndDueDate(base)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
            // Area Konten: Jika belum ada mata pelajaran & kelas guru, tampilkan empty state ilustrasi dan tombol sesuai PRD
            if (subjectList.isEmpty() && filterIdx == 0 && tasks.isEmpty() && classrooms.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ilustrasi_tugas),
                        contentDescription = "Ilustrasi Belajar di Meja",
                        modifier = Modifier.size(240.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Belum Ada Mata Pelajaran",
                        fontSize = 20.sp,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = TaskTitleDark,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Kamu belum menambahkan mata pelajaran.\nYuk, buat mata pelajaran pertamamu!",
                        fontSize = 13.5.sp,
                        color = Color(0xFF646A63),
                        lineHeight = 20.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    androidx.compose.material3.Button(
                        onClick = { showAddSubjectDialog = true },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = TaskFabGreen),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah Mapel",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tambahkan Mata Pelajaran",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                // Tampilkan Kategori Mata Pelajaran & Daftar Tugas
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header Mata Pelajaran
                    if (subjectList.isNotEmpty() && filterIdx != 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mata Pelajaran (${subjectList.size})",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TaskTitleDark,
                                fontFamily = LoraFontFamily
                            )
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAddSubjectDialog = true },
                                color = Color(0xFFE2EAD9)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Tambah mata pelajaran",
                                        tint = TaskHeaderGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Tambah",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TaskHeaderGreen
                                    )
                                }
                            }
                        }
                        subjectList.forEach { subject ->
                            SubjectCardItem(
                                subjectName = subject,
                                taskCount = subjectCounts[subject.lowercase()] ?: 0,
                                onClick = {
                                    onNavigateToSubjectDetail(subject)
                                },
                                onDelete = { subjectToDelete = subject }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Daftar Tugas Terkait Filter (disembunyikan saat tab khusus Kelas Guru dipilih)
                    if (filterIdx != 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daftar Tugas",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TaskTitleDark,
                                fontFamily = LoraFontFamily
                            )
                            if (subjectList.isNotEmpty() && filterIdx != 2) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onNavigateToAddTaskChoice() },
                                    color = Color(0xFFE2EAD9)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Tambah tugas",
                                            tint = TaskHeaderGreen,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Tambah Tugas",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TaskHeaderGreen
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredTasks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Belum ada tugas pada kategori ini.",
                                    color = Color(0xFF777777),
                                    fontSize = 13.5.sp
                                )
                            }
                        } else {
                            filteredTasks.forEach { task ->
                                TaskRowCard(
                                    task = task,
                                    onClick = { onOpenTask(task.id) },
                                    onPreviewAttachment = { selectedTaskForPreview = task }
                                )
                            }
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filterIdx != 1 && filterIdx != 3) {
                    Text(
                        "Kelompok Saya (${groups.size})", fontSize = 19.sp,
                        fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold, color = TaskTitleDark
                    )
                    if (groups.isEmpty()) {
                        Text("Belum bergabung dengan kelompok.", color = TaskChipInactiveText)
                    }
                    groups.forEach { (id, name) ->
                        Card(onClick = { onOpenGroup(id) }, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Group, contentDescription = null, tint = TaskHeaderGreen)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(name, fontWeight = FontWeight.SemiBold, color = TaskTitleDark)
                                    Text("${groupTaskCounts[id] ?: 0} tugas", fontSize = 12.sp, color = TaskChipInactiveText)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null,
                                    modifier = Modifier.size(16.dp), tint = TaskHeaderGreen)
                            }
                        }
                    }
                    Button(onClick = onNavigateToGroupDetail, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TaskHeaderGreen)) {
                        Text("Kelola Kelompok")
                    }
                }
            }
            if (filterIdx == 0 || filterIdx == 3) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Kelas Guru (${classrooms.size})", fontSize = 19.sp,
                            fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold, color = TaskTitleDark
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showJoinClassDialog = true },
                            color = Color(0xFFE2EAD9)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = TaskHeaderGreen, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Gabung Kelas", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TaskHeaderGreen)
                            }
                        }
                    }
                    if (classrooms.isEmpty()) {
                        Text(
                            "Belum bergabung ke kelas pengajar. Masukkan kode/link dari guru untuk bergabung.",
                            fontSize = 12.5.sp,
                            color = TaskChipInactiveText
                        )
                    } else {
                        classrooms.forEach { cls ->
                            ClassroomSummaryCard(
                                classroom = cls,
                                isTeacher = false,
                                onClick = { onOpenClassroom(cls.id) }
                            )
                        }
                        val teacherTasks = classrooms.flatMap { cls -> cls.tasks.map { ct -> cls to ct } }
                        if (teacherTasks.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tugas dari Pengajar (${teacherTasks.size})", fontSize = 17.sp,
                                fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold, color = TaskTitleDark
                            )
                            teacherTasks.forEach { (cls, ct) ->
                                val ctOverdue = TaskDateUtils.isOverdue(ct.deadline, completed = ct.mySubmission != null)
                                val (bgBadge, fgBadge, txtBadge) = when {
                                    ct.mySubmission != null -> Triple(Color(0xFFCEE7D0), Color(0xFF2E5C34), "Terkumpul")
                                    ctOverdue -> Triple(Color(0xFFFDECEC), Color(0xFFB91C1C), "Ditutup")
                                    else -> Triple(Color(0xFFFEF4E5), Color(0xFFB45309), "Belum Kumpul")
                                }
                                Card(
                                    onClick = { onOpenClassroomTask(cls.id, ct.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "${cls.name}${if (cls.subjectName.isNotBlank()) " • ${cls.subjectName}" else ""}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TaskHeaderGreen
                                            )
                                            Text(
                                                text = ct.title,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = LoraFontFamily,
                                                color = TaskTitleDark
                                            )
                                            Text(
                                                text = TaskDateUtils.formatDeadlineBadge(ct.deadline, completed = ct.mySubmission != null),
                                                fontSize = 11.5.sp,
                                                color = if (ctOverdue) Color(0xFFB91C1C) else Color(0xFF5C5648)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(color = bgBadge, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                text = txtBadge,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = fgBadge,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
        }

        // 6. Bottom Navigation Bar Sticky (Tab Tugas Aktif Sesuai media_1789792065543.jpg)
        if (showBottomBar) {
            AppBottomNavigationBar(
                selectedTab = BottomNavTab.TUGAS,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToTasks = { },
                onNavigateToSchedule = onNavigateToSchedule,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // 7. Pop-up Tambah Mata Pelajaran dengan Backdrop Dim & Blur Sesuai media_1789271708996.png
        if (showAddSubjectDialog) {
            AddSubjectDialog(
                onDismiss = { showAddSubjectDialog = false },
                onSave = { subjectName ->
                    onAddSubject(subjectName.trim()) { showAddSubjectDialog = false }
                }
            )
        }

        // Pop-up Gabung Kelompok dengan Kode Undangan
        if (showJoinGroupDialog) {
            JoinGroupDialog(
                onDismiss = { showJoinGroupDialog = false },
                onJoin = { code ->
                    onJoinGroupWithCode(code) { showJoinGroupDialog = false }
                }
            )
        }

        if (showJoinClassDialog) {
            JoinClassroomDialog(
                onDismiss = { showJoinClassDialog = false },
                onJoin = { code ->
                    onJoinClassroomWithCode(code) { showJoinClassDialog = false }
                }
            )
        }

        if (selectedTaskForPreview != null) {
            TaskImagePreviewDialog(
                task = selectedTaskForPreview!!,
                onDismiss = { selectedTaskForPreview = null },
                onDownloadAttachment = onDownloadAttachment
            )
        }

        // Konfirmasi Hapus Mata Pelajaran
        if (subjectToDelete != null) {
            AlertDialog(
                onDismissRequest = { subjectToDelete = null },
                title = {
                    Text(
                        text = "Hapus Mata Pelajaran",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily
                    )
                },
                text = {
                    Text("Apakah kamu yakin ingin menghapus mata pelajaran '$subjectToDelete'? Mata pelajaran yang masih dipakai oleh tugas individu atau jadwal pelajaran tidak dapat dihapus.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteSubject(subjectToDelete!!)
                            subjectToDelete = null
                        }
                    ) {
                        Text("Hapus", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { subjectToDelete = null }) {
                        Text("Batal", color = Color(0xFF555555))
                    }
                }
            )
        }
    }
}


// ---------------- FILTER CHIP PILL ----------------
@Composable
private fun TaskFilterChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        color = if (isSelected) TaskChipActiveBg else TaskChipInactiveBg
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.White else TaskChipInactiveText,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

// ---------------- SUBJECT CARD ITEM ----------------
@Composable
private fun SubjectCardItem(
    subjectName: String,
    taskCount: Int = 0,
    onClick: () -> Unit,
    onDelete: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(TaskHeaderGreen)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = subjectName,
                        fontSize = 16.sp,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = TaskTitleDark
                    )
                    Text(
                        text = "$taskCount tugas aktif",
                        fontSize = 11.5.sp,
                        color = Color(0xFF666666)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus Mata Pelajaran",
                        tint = Color(0xFFD9534F),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "Buka Tugas",
                    tint = Color(0xFF7A8680),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

// ---------------- TASK ROW CARD ----------------
@Composable
private fun TaskRowCard(
    task: SubjectTaskItem,
    onClick: () -> Unit,
    onPreviewAttachment: (() -> Unit)? = null
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
        ) {
            if (TaskDateUtils.isOverdue(task.due, task.completed)) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(Color(0xFFD9534F))
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = Color(0xFFE9E1E3),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (task.isUrgent) "PENTING" else "TUGAS",
                            color = Color(0xFF6F3B40),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = Color(0xFFF0F2F0),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (task.isGroup) "KELOMPOK" else "INDIVIDU",
                            color = Color(0xFF334A3E),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = TaskTitleDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = task.subject,
                        fontSize = 11.5.sp,
                        color = Color(0xFF666666)
                    )
                    val displayText = TaskDateUtils.formatDeadlineBadge(task.due, task.completed)
                    Text(
                        text = displayText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (TaskDateUtils.isOverdue(task.due, task.completed)) Color(0xFFD9534F) else Color(0xFF666666)
                    )
                }
                if (task.isGroup) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val barColor = when (task.approvalStatus.lowercase()) {
                            "approved" -> Color(0xFF3F6B43)
                            "pending" -> Color(0xFFC27A1A)
                            "rejected" -> Color(0xFFD9534F)
                            else -> Color(0xFF4F7366)
                        }
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { task.progress.coerceIn(0, 100) / 100f },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = barColor,
                            trackColor = Color(0xFFEDE8DF)
                        )
                        Text(
                            text = "${task.progress}% • ${TaskProgressUtils.groupTaskBadgeLabel(task.progress, task.approvalStatus)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = barColor
                        )
                    }
                }
                val hasUrl = remember(task.description, task.notes) {
                    task.description.contains("http://") || task.description.contains("https://") ||
                        task.notes.contains("http://") || task.notes.contains("https://")
                }
                val attList = task.effectiveAttachments()
                if (attList.isNotEmpty() || hasUrl) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFE8EFEA))
                            .clickable { onPreviewAttachment?.invoke() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Lampiran",
                            tint = TaskHeaderGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${attList.size.coerceAtLeast(1)} Lampiran ›",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TaskHeaderGreen
                        )
                    }
                }
            }
        }
    }
}

// ---------------- POP UP TAMBAH MATA PELAJARAN (media_1789271708996.png) ----------------
@Composable
fun AddSubjectDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var subjectName by rememberSaveable { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Consume clicks to prevent dismiss, but children still receive touch
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Kartu Form Putih Berbingkai Halus
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        // Label: Nama Mata Pelajaran
                        Text(
                            text = "Nama Mata Pelajaran",
                            color = Color(0xFF555555),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Input Field
                        OutlinedTextField(
                            value = subjectName,
                            onValueChange = { subjectName = it; errorMsg = "" },
                            placeholder = {
                                Text(
                                    text = "Contoh: Fisika",
                                    color = Color(0xFF888899),
                                    fontSize = 14.5.sp
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TaskHeaderGreen,
                                unfocusedBorderColor = Color(0xFFE5E0D3),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            textStyle = TextStyle(fontSize = 14.5.sp, color = Color(0xFF333333))
                        )

                        if (errorMsg.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = errorMsg,
                                color = Color(0xFFD9534F),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Deskripsi Bantuan Sesuai Desain
                        Text(
                            text = "Pastikan nama mata pelajaran unik untuk menghindari kebingungan dalam jadwal Anda.",
                            color = Color(0xFF777777),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tombol Hijau Sage "+ Simpan Mata Pelajaran"
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .clickable {
                            if (subjectName.isNotBlank()) {
                                onSave(subjectName)
                            } else {
                                errorMsg = "Nama mata pelajaran tidak boleh kosong."
                            }
                        },
                    color = Color(0xFF466A5D),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add",
                                tint = Color(0xFF466A5D),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Simpan Mata Pelajaran",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ---------------- DIALOG GABUNG KELOMPOK DENGAN KODE (FigCraft Node 1374) ----------------
@Composable
fun JoinGroupDialog(
    initialCode: String = "",
    onDismiss: () -> Unit = {},
    onJoin: (String) -> Unit = {}
) {
    var inviteCode by rememberSaveable(initialCode) { mutableStateOf(initialCode) }
    var errorMsg by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFFE5E0D3), RoundedCornerShape(24.dp)),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gabung Kelompok",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF2E4841)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xFF5C5648),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Image(
                    painter = painterResource(id = R.drawable.ilustrasi_gabung_kelompok),
                    contentDescription = "Gabung Kelompok",
                    modifier = Modifier.size(160.dp, 150.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Masukkan kode undangan 8 karakter atau tempel tautan yang dibagikan oleh Owner kelompok.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = Color(0xFF5C5648),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (errorMsg.isNotEmpty()) {
                    Text(
                        text = errorMsg,
                        color = Color(0xFFD9534F),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }

                Text(
                    text = "KODE UNDANGAN / TAUTAN GRUP *",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2D312E),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it; errorMsg = "" },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = TaskHeaderGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    placeholder = { Text("Contoh: ABC123Z4 atau link undangan", fontSize = 12.5.sp, color = Color(0xFF7A8680)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TaskHeaderGreen,
                        unfocusedBorderColor = Color(0xFFD6CEBF),
                        focusedContainerColor = Color(0xFFF5F3ED),
                        unfocusedContainerColor = Color(0xFFF5F3ED)
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val cleaned = inviteCode.trim().substringAfterLast('/')
                        if (cleaned.isBlank()) {
                            errorMsg = "Kode undangan tidak boleh kosong!"
                            return@Button
                        }
                        onJoin(cleaned)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = TaskHeaderGreen)
                ) {
                    Text(
                        text = "Gabung Kelompok Sekarang",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF0ECE5))
                ) {
                    Text(
                        text = "Batal",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2E4841)
                    )
                }
            }
        }
    }
}
