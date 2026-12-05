package com.jadwalstudio.app.ui.screens

import com.jadwalstudio.app.ui.theme.LoraFontFamily
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.jadwalstudio.app.R
import com.jadwalstudio.app.ui.components.AppBottomNavigationBar
import com.jadwalstudio.app.ui.components.BottomNavTab
import com.jadwalstudio.app.utils.TaskDateUtils
import com.jadwalstudio.app.utils.TaskProgressUtils
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

val IsiBgCream = Color(0xFFF5F3ED)
val IsiGreen = Color(0xFF4F7366)
val IsiTitleDark = Color(0xFF2E4841)

data class TaskAttachmentItem(
    val id: String = "",
    val uri: String? = null,
    val name: String = "Lampiran Tugas",
    val sizeBytes: Long = 0L
)

data class SubjectTaskItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val isUrgent: Boolean,
    val isGroup: Boolean,
    val due: String,
    val completed: Boolean = false,
    val subject: String = "Bahasa Indonesia",
    val attachedImageUri: String? = null,
    val attachedImageName: String? = null,
    val attachedSizeBytes: Long = 0L,
    val attachments: List<TaskAttachmentItem> = emptyList(),
    val status: String = "To Do",
    val progress: Int = if (completed || status == "Done") 100 else 0,
    val assigneeIds: List<String> = emptyList(),
    val reminderOffsetsMinutes: List<Int> = listOf(4320, 1440, 60),
    val groupId: String? = null,
    val groupName: String = "",
    val description: String = "",
    val notes: String = "",
    val approvalStatus: String = "none",
    val leaderNote: String = ""
)

fun SubjectTaskItem.effectiveAttachments(): List<TaskAttachmentItem> =
    if (attachments.isNotEmpty()) attachments
    else if (!attachedImageUri.isNullOrBlank() || !attachedImageName.isNullOrBlank()) {
        listOf(
            TaskAttachmentItem(
                id = id,
                uri = attachedImageUri,
                name = attachedImageName ?: "Lampiran Tugas",
                sizeBytes = attachedSizeBytes
            )
        )
    } else emptyList()

@Composable
fun TaskDetailScreen(
    subjectName: String = "Bahasa Indonesia",
    tasks: List<SubjectTaskItem> = emptyList(),
    schedules: List<ScheduleItem> = emptyList(),
    onNavigateBack: () -> Unit = {},
    onNavigateToAddTask: () -> Unit = {},
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToSchedule: () -> Unit = {},
    onToggleTaskComplete: (String) -> Unit = {},
    onDeleteTask: (String) -> Unit = {},
    onOpenTask: (String) -> Unit = {},
    onDownloadAttachment: ((SubjectTaskItem) -> Unit)? = null,
    onRenameSubject: ((newName: String, onSaved: () -> Unit) -> Unit)? = null,
    showBottomBar: Boolean = true
) {
    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    var selectedTaskForImage by remember { mutableStateOf<SubjectTaskItem?>(null) }
    var taskToDelete by remember { mutableStateOf<SubjectTaskItem?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val subjectTasks = remember(tasks, subjectName) {
        val matching = tasks.filter { it.subject.equals(subjectName, ignoreCase = true) }
        TaskDateUtils.sortTasksByPriorityAndDueDate(matching)
    }
    val activeCount = subjectTasks.count { !it.completed }
    val doneCount = subjectTasks.count { it.completed }
    val totalCount = subjectTasks.size

    val filters = listOf("Semua ($totalCount)", "Aktif ($activeCount)", "Selesai ($doneCount)")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IsiBgCream)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 110.dp)
        ) {
            // Header Hijau Sage Gelap (FigCraft Node 1393)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(IsiGreen)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subjectName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LoraFontFamily,
                                color = Color.White,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$activeCount Tugas Aktif • $doneCount Tugas Selesai",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    if (onRenameSubject != null) {
                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showRenameDialog = true },
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Ubah Nama Mata Pelajaran",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Filter Pills: Semua (N), Aktif (N), Selesai (N) (FigCraft Node 1411)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEachIndexed { index, label ->
                    val isActive = selectedFilterIndex == index
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedFilterIndex = index },
                        color = if (isActive) Color(0xFF2D463E) else Color(0xFFEDE8DF),
                        shape = CircleShape
                    ) {
                        Text(
                            text = label,
                            color = if (isActive) Color.White else Color(0xFF5C5648),
                            fontSize = 12.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val filterIdx = selectedFilterIndex
            run {
            val filteredList = when (filterIdx) {
                1 -> subjectTasks.filter { !it.completed }
                2 -> subjectTasks.filter { it.completed }
                else -> subjectTasks
            }

            // Task List
            if (filteredList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE8EFEA),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Tugas Kosong",
                                tint = Color(0xFF4F7366),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Belum Ada Tugas",
                        fontSize = 18.sp,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = IsiTitleDark,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Belum ada tugas untuk mata pelajaran ini.\nYuk, tambahkan tugas barumu sekarang!",
                        fontSize = 13.sp,
                        color = Color(0xFF7A8680),
                        lineHeight = 18.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onNavigateToAddTask,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah Tugas",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tambah Tugas",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    filteredList.forEach { task ->
                    val daysRemaining = TaskDateUtils.getDaysRemaining(task.due)
                    val isOverdue = TaskDateUtils.isOverdue(task.due, task.completed)
                    val isNearDeadline = !task.completed && !isOverdue && daysRemaining in 0L..3L
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onOpenTask(task.id)
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (task.completed) Color(0xFFFAF9F6) else Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                // Badges Row (FigCraft 1420)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    if (task.completed) {
                                        Surface(
                                            color = Color(0xFFE8EFEA),
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Text(
                                                text = "SELESAI",
                                                color = Color(0xFF4F7366),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = if (task.isUrgent) Color(0xFFFBECEC) else Color(0xFFE8EFEA),
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Text(
                                                text = if (task.isUrgent) "PRIORITAS" else "BIASA",
                                                color = if (task.isUrgent) Color(0xFFD9534F) else Color(0xFF2E4841),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (isOverdue || isNearDeadline) {
                                            Surface(
                                                color = Color(0xFFFFF3E0),
                                                shape = RoundedCornerShape(5.dp)
                                            ) {
                                                Text(
                                                    text = if (isOverdue) "TERLAMBAT" else "MENDEKATI DEADLINE",
                                                    color = if (isOverdue) Color(0xFFB91C1C) else Color(0xFFB45309),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        color = Color(0xFFF0ECE5),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = if (task.isGroup) "KELOMPOK" else "INDIVIDU",
                                            color = Color(0xFF5C5648),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = task.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LoraFontFamily,
                                    color = if (task.completed) Color(0xFF6B706B) else IsiTitleDark
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = "Deadline",
                                            tint = if (isOverdue) Color(0xFFB91C1C) else Color(0xFF6B706B),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val displayText = TaskDateUtils.formatDeadlineBadge(task.due, task.completed)
                                        Text(
                                            text = displayText,
                                            fontSize = 11.5.sp,
                                            color = if (isOverdue) Color(0xFFB91C1C) else Color(0xFF5C5648),
                                            fontWeight = if (isOverdue) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }

                                    val hasUrl = remember(task.description, task.notes) {
                                        task.description.contains("http://") || task.description.contains("https://") ||
                                            task.notes.contains("http://") || task.notes.contains("https://")
                                    }
                                    val attList = task.effectiveAttachments()
                                    if (attList.isNotEmpty() || hasUrl) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { selectedTaskForImage = task }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = "Lampiran",
                                                tint = IsiGreen,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "${attList.size.coerceAtLeast(1)} Lampiran ›",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IsiGreen
                                            )
                                        }
                                    }
                                }

                                if (task.isGroup) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { task.progress.coerceIn(0, 100) / 100f },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = IsiGreen,
                                            trackColor = Color(0xFFEDE8DF)
                                        )
                                        Text(
                                            text = "${task.progress}% • ${TaskProgressUtils.statusLabelForProgress(task.progress)}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IsiTitleDark
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Aksi Kanan: Tombol Centang & Hapus
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { onToggleTaskComplete(task.id) },
                                    color = if (task.completed) IsiGreen else Color.Transparent,
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        2.dp,
                                        if (task.completed) IsiGreen else Color(0xFFBDC5BD)
                                    )
                                ) {
                                    if (task.completed) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selesai",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                IconButton(
                                    onClick = { taskToDelete = task },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus Tugas",
                                        tint = Color(0xFFD9534F),
                                        modifier = Modifier.size(17.dp)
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

        // Floating Action Button Bulat Sage Green (+) hanya tampil jika list tidak kosong (hindari duplikat dengan tombol empty state)
        val isEmptyForCurrentFilter = when (selectedFilterIndex) {
            1 -> activeCount == 0
            2 -> doneCount == 0
            else -> totalCount == 0
        }
        if (!isEmptyForCurrentFilter) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 96.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .clickable { onNavigateToAddTask() },
                    color = IsiGreen,
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah Tugas",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        if (showBottomBar) {
            AppBottomNavigationBar(
                selectedTab = BottomNavTab.TUGAS,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToTasks = onNavigateBack,
                onNavigateToSchedule = onNavigateToSchedule,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (selectedTaskForImage != null) {
            TaskImagePreviewDialog(
                task = selectedTaskForImage!!,
                onDismiss = { selectedTaskForImage = null },
                onDownloadAttachment = onDownloadAttachment,
                onToggleComplete = {
                    onToggleTaskComplete(it)
                    selectedTaskForImage = selectedTaskForImage?.copy(completed = !selectedTaskForImage!!.completed)
                }
            )
        }

        if (showRenameDialog && onRenameSubject != null) {
            var newSubjectName by remember(subjectName) { mutableStateOf(subjectName) }
            var renameError by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                containerColor = Color.White,
                title = {
                    Text(
                        text = "Ubah Nama Mata Pelajaran",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = IsiTitleDark
                    )
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = newSubjectName,
                            onValueChange = { newSubjectName = it; renameError = "" },
                            placeholder = { Text("Nama mata pelajaran") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IsiGreen,
                                unfocusedBorderColor = Color(0xFFD6CEBF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (renameError.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(renameError, color = Color(0xFFD9534F), fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val trimmed = newSubjectName.trim()
                            if (trimmed.isBlank()) {
                                renameError = "Nama mata pelajaran tidak boleh kosong."
                                return@TextButton
                            }
                            onRenameSubject(trimmed) { showRenameDialog = false }
                        }
                    ) {
                        Text("Simpan", color = IsiGreen, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text("Batal", color = Color(0xFF5C5648))
                    }
                }
            )
        }

        if (taskToDelete != null) {
            AlertDialog(
                onDismissRequest = { taskToDelete = null },
                containerColor = Color.White,
                title = {
                    Text(
                        text = "Hapus Tugas",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily
                    )
                },
                text = {
                    Text("Apakah kamu yakin ingin menghapus tugas '${taskToDelete?.title}'?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteTask(taskToDelete!!.id)
                            taskToDelete = null
                        }
                    ) {
                        Text("Hapus", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { taskToDelete = null }) {
                        Text("Batal", color = Color(0xFF555555))
                    }
                }
            )
        }
    }
}

// ==========================================
// DIALOG PREVIEW LAMPIRAN TUGAS (FigCraft Node 1512)
// ==========================================
@Composable
fun TaskImagePreviewDialog(
    task: SubjectTaskItem,
    onDismiss: () -> Unit,
    onToggleComplete: (String) -> Unit = {},
    onDownloadAttachment: ((SubjectTaskItem) -> Unit)? = null,
    initialAttachmentId: String? = null,
    onDownloadAttachmentItem: ((SubjectTaskItem, TaskAttachmentItem) -> Unit)? = null
) {
    val context = LocalContext.current
    val items = remember(task) { task.effectiveAttachments() }
    var selectedIndex by remember(task.id, items, initialAttachmentId) {
        val idx = if (!initialAttachmentId.isNullOrBlank()) {
            items.indexOfFirst { it.id == initialAttachmentId || it.uri == initialAttachmentId }
        } else 0
        mutableStateOf(idx.coerceAtLeast(0))
    }
    val currentItem = items.getOrNull(selectedIndex)
    val activeUri = currentItem?.uri ?: task.attachedImageUri
    val activeName = currentItem?.name ?: task.attachedImageName ?: "Lampiran Tugas"
    val activeSizeBytes = currentItem?.sizeBytes ?: task.attachedSizeBytes

    val bitmap = remember(activeUri) {
        if (!activeUri.isNullOrBlank() && activeUri != "sample_mtk") {
            runCatching {
                val uri = Uri.parse(activeUri)
                if (uri.scheme == "file" && uri.path != null) {
                    BitmapFactory.decodeFile(uri.path)?.asImageBitmap()
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }
            }.getOrNull()
        } else {
            null
        }
    }

    val linkUrl = remember(task.description, task.notes) {
        Regex("https?://[^\\s]+").find("${task.description} ${task.notes}")?.value
    }
    val fileName = activeName.takeIf { it.isNotBlank() } ?: "Lampiran Tugas"
    val fileExt = fileName.substringAfterLast('.', "").uppercase()
    val sizeText = remember(activeSizeBytes) {
        when {
            activeSizeBytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", activeSizeBytes / (1024.0 * 1024.0))
            activeSizeBytes >= 1024L -> "${activeSizeBytes / 1024L} KB"
            activeSizeBytes > 0L -> "${activeSizeBytes} B"
            else -> ""
        }
    }
    val fileMetaLabel = remember(fileName, sizeText, fileExt) {
        listOfNotNull(
            fileName,
            sizeText.takeIf { it.isNotBlank() },
            fileExt.takeIf { it.isNotBlank() && it.length <= 5 }
        ).joinToString(" • ")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFFE5E0D3), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header: Subject Pill + Close X (FigCraft 1515)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFE8EFEA)
                    ) {
                        Text(
                            text = task.subject,
                            color = Color(0xFF2E4841),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xFF5C5648),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = task.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = IsiTitleDark
                )

                if (items.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items.forEachIndexed { idx, att ->
                            val selected = idx == selectedIndex
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Color(0xFF4F7366) else Color(0xFFF5F3ED),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color(0xFF4F7366) else Color(0xFFE4E0D3)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedIndex = idx }
                            ) {
                                Text(
                                    text = "${idx + 1}. ${att.name}",
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else Color(0xFF2E4841),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // File Meta Bar (FigCraft 1521)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFAF9F6),
                    border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = Color(0xFF4F7366),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = fileMetaLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF4C4637),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Preview Canvas Box (FigCraft 1524)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 320.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF5F3ED),
                    border = BorderStroke(1.dp, Color(0xFFDCE0D5))
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Foto Lampiran Tugas",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ilustrasi_preview_lampiran),
                                contentDescription = "Pratinjau Dokumen & Foto Lampiran",
                                modifier = Modifier.size(144.dp),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Pratinjau Dokumen & Foto Lampiran",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LoraFontFamily,
                                color = IsiTitleDark,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Menampilkan foto lampiran langsung dari kamera/galeri atau membuka dokumen PDF & tautan URL asli.",
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = Color(0xFF5C5648),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                if (!linkUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(linkUrl))
                                    )
                                }
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEBF2EE),
                        border = BorderStroke(1.dp, Color(0xFFD2E2D9))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = Color(0xFF2E4841),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = linkUrl.removePrefix("https://").removePrefix("http://"),
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E4841),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Buka ↗",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4F7366)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Footer Buttons (FigCraft 1533)
                val hasFile = items.isNotEmpty() || !activeUri.isNullOrBlank() || !task.attachedImageName.isNullOrBlank()
                val canDownload = hasFile && (onDownloadAttachmentItem != null || onDownloadAttachment != null || !activeUri.isNullOrBlank())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (canDownload && currentItem != null && onDownloadAttachmentItem != null) {
                                onDownloadAttachmentItem(task, currentItem)
                            } else if (canDownload && onDownloadAttachment != null) {
                                onDownloadAttachment(
                                    task.copy(
                                        attachedImageUri = activeUri,
                                        attachedImageName = activeName,
                                        attachedSizeBytes = activeSizeBytes
                                    )
                                )
                            } else if (!linkUrl.isNullOrBlank()) {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(linkUrl))
                                    )
                                }
                            } else {
                                onToggleComplete(task.id)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF0ECE5)
                        )
                    ) {
                        if (canDownload || !linkUrl.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = IsiTitleDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Unduh File",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = IsiTitleDark
                            )
                        } else {
                            Text(
                                text = if (task.completed) "Batal Selesai" else "Tandai Selesai",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = IsiTitleDark
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4F7366)
                        )
                    ) {
                        Text(
                            text = "Tutup Pratinjau",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

// Visual Lembar Tugas Soal Matematika (Grid Kertas Berpetak & Rumus)
@Composable
fun MathTaskExerciseVisual() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFDFC))
    ) {
        // Grid pattern
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 20.dp.toPx()
            for (x in 0..(size.width / step).toInt()) {
                drawLine(
                    color = Color(0xFFE6EFEA),
                    start = Offset(x * step, 0f),
                    end = Offset(x * step, size.height),
                    strokeWidth = 1f
                )
            }
            for (y in 0..(size.height / step).toInt()) {
                drawLine(
                    color = Color(0xFFE6EFEA),
                    start = Offset(0f, y * step),
                    end = Offset(size.width, y * step),
                    strokeWidth = 1f
                )
            }

            // Sketsa Kurva Parabola Grafik Fungsi Kuadrat
            val graphOrigin = Offset(size.width - 60.dp.toPx(), 90.dp.toPx())
            // Sumbu X & Y
            drawLine(
                color = Color(0xFF8FA89B),
                start = Offset(graphOrigin.x - 45.dp.toPx(), graphOrigin.y),
                end = Offset(graphOrigin.x + 45.dp.toPx(), graphOrigin.y),
                strokeWidth = 1.5f
            )
            drawLine(
                color = Color(0xFF8FA89B),
                start = Offset(graphOrigin.x, graphOrigin.y - 45.dp.toPx()),
                end = Offset(graphOrigin.x, graphOrigin.y + 45.dp.toPx()),
                strokeWidth = 1.5f
            )

            // Kurva Parabola
            val path = Path().apply {
                val startX = graphOrigin.x - 35.dp.toPx()
                val peakY = graphOrigin.y - 30.dp.toPx()
                moveTo(startX, graphOrigin.y + 35.dp.toPx())
                quadraticBezierTo(graphOrigin.x, peakY - 10.dp.toPx(), graphOrigin.x + 35.dp.toPx(), graphOrigin.y + 35.dp.toPx())
            }
            drawPath(path = path, color = Color(0xFF2C6B53), style = Stroke(width = 3f))
        }

        // Teks Soal Lembar Latihan Matematika
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF2E4841)
            ) {
                Text(
                    text = " LEMBAR SOAL TUGAS MTK ",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Bab 2: Persamaan & Fungsi Kuadrat",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E2D27)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "1. Tentukan akar-akar persamaan dari:\n    x² - 5x + 6 = 0",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF2E3A34),
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "2. Diketahui kurva f(x) = x² - 4x + 3:\n    a. Tentukan titik potong sumbu X & Y\n    b. Tentukan koordinat titik puncak (Xp, Yp)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF2E3A34),
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "3. Hitung diskriminan (D = b² - 4ac) dari:\n    2x² + 3x - 5 = 0",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF2E3A34),
                lineHeight = 16.sp
            )
        }
    }
}
