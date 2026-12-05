package com.jadwalstudio.app.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import com.jadwalstudio.app.ui.components.ReminderPickerField
import com.jadwalstudio.app.utils.TaskProgressUtils
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jadwalstudio.app.R
import com.jadwalstudio.app.data.TaskHistoryEntry
import com.jadwalstudio.app.data.items
import com.jadwalstudio.app.data.strings
import com.jadwalstudio.app.data.json
import com.jadwalstudio.app.ui.theme.BgCream
import com.jadwalstudio.app.ui.theme.LoraFontFamily
import org.json.JSONObject

@Composable
fun StudioPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(BgCream).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = Color(0xFF2E4841))
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LoraFontFamily,
                color = Color(0xFF2E4841),
                modifier = Modifier.weight(1f)
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun GroupHubScreen(
    groups: List<JSONObject>,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onOpen: (String) -> Unit,
    onJoin: (String) -> Unit,
    initialInvite: String = "",
    tasks: List<SubjectTaskItem> = emptyList(),
    currentUserId: String = ""
) {
    var showJoinDialog by rememberSaveable(initialInvite) { mutableStateOf(initialInvite.isNotBlank()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3ED))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 110.dp)
        ) {
            // Header: < Daftar Kelompok (FigCraft 1302)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF2E4841),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Daftar Kelompok",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Hero Card: Kolaborasi Kelompok (FigCraft 1307)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kolaborasi Kelompok",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LoraFontFamily,
                                color = Color(0xFF2E4841)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Kelola tim belajar, bagikan tugas, dan pantau progres bersama dalam satu ruang.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = Color(0xFF5C5648)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.ilustrasi_tugas_kelompok),
                            contentDescription = "Kolaborasi Kelompok",
                            modifier = Modifier.size(92.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreate,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366)),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "+ Buat Kelompok",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFF4F7366), RoundedCornerShape(10.dp))
                                .clickable { showJoinDialog = true },
                            color = Color(0xFFF5F3ED),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = Color(0xFF2E4841),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Gabung via Kode",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E4841),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "KELOMPOK SAYA (${groups.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = Color(0xFF5C5648)
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (groups.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Belum Ada Kelompok",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = LoraFontFamily,
                            color = Color(0xFF2E4841)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Buat kelompok baru atau gabung memakai kode undangan dari temanmu.",
                            fontSize = 12.5.sp,
                            color = Color(0xFF5C5648),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    groups.forEach { group ->
                        val gid = group.optString("id")
                        val isOwner = group.optString("owner_id") == currentUserId
                        val memberCount = group.items("members").size
                        val groupTasks = tasks.filter { it.groupId == gid }
                        val doneTasks = groupTasks.count { it.completed }
                        val totalTasks = groupTasks.size
                        val percent = if (totalTasks > 0) (doneTasks * 100) / totalTasks else 0
                        val subjectLabel = group.optString("subject_name")
                            .takeUnless { it.isBlank() || it == "null" }
                            ?: groupTasks.firstOrNull()?.subject?.takeIf { it.isNotBlank() }
                            ?: group.optString("description").takeIf { it.isNotBlank() }
                            ?: "Kelompok"

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color(0xFFE5E0D3), RoundedCornerShape(14.dp))
                                .clickable { onOpen(gid) },
                            color = Color.White,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (isOwner) Color(0xFFE8EFEA) else Color(0xFFF0ECE5),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = subjectLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOwner) Color(0xFF2E4841) else Color(0xFF5C5648),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    Surface(
                                        color = if (isOwner) Color(0xFF4F7366) else Color(0xFFE8E2D5),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = if (isOwner) "Owner (Ketua)" else "Member (Anggota)",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOwner) Color.White else Color(0xFF5C5648),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = group.optString("name", "Kelompok"),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LoraFontFamily,
                                    color = Color(0xFF2E4841)
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                LinearProgressIndicator(
                                    progress = { if (totalTasks > 0) doneTasks.toFloat() / totalTasks.toFloat() else 0f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = Color(0xFF4F7366),
                                    trackColor = Color(0xFFE8EFEA)
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Group,
                                            contentDescription = null,
                                            tint = Color(0xFF6B706B),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$memberCount Anggota • $doneTasks/$totalTasks Tugas Selesai ($percent%)",
                                            fontSize = 12.sp,
                                            color = Color(0xFF5C5648)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Buka kelompok",
                                        tint = Color(0xFF4F7366),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJoinDialog) {
        JoinGroupDialog(
            initialCode = initialInvite,
            onDismiss = { showJoinDialog = false },
            onJoin = { code ->
                showJoinDialog = false
                onJoin(code)
            }
        )
    }
}

@Composable
fun ConnectedGroupDetail(group: JSONObject, tasks: List<JSONObject>, userId: String, onBack: () -> Unit,
                         onAddTask: () -> Unit, onTask: (String) -> Unit, onMembers: () -> Unit,
                         onInvite: () -> Unit, onLogs: () -> Unit,
                         onTransferOwnership: () -> Unit = {},
                         onAllTasks: () -> Unit = {},
                         onDashboard: () -> Unit = {}, onTasks: () -> Unit = {}, onSchedule: () -> Unit = {},
                         showBottomBar: Boolean = true) {
    val owner = group.items("members").firstOrNull { it.optString("id") == group.optString("owner_id") }
    GroupDetailScreen(
        groupName = group.optString("name", "Kelompok"),
        tasks = tasks.map {
            val statusStr = it.optString("status")
            val prog = it.optInt("progress", if (statusStr == "Done") 100 else 0)
            GroupTaskItem(
                id = it.optString("id"),
                title = it.optString("title"),
                dueText = it.optString("deadline"),
                status = statusStr,
                progress = prog,
                approvalStatus = it.optString("approval_status", "none"),
                leaderNote = it.optString("leader_note")
            )
        },
        onNavigateBack = onBack, onNavigateToAllGroupTasks = onAllTasks, onNavigateToMembers = onMembers, onNavigateToInviteLink = onInvite,
        onNavigateToLogs = onLogs, onNavigateToTransferOwnership = onTransferOwnership,
        onNavigateToDashboard = onDashboard, onNavigateToTasks = onTasks,
        onNavigateToSchedule = onSchedule, onAddTask = onAddTask, onOpenTask = onTask,
        ownerName = owner?.optString("name") ?: "", memberCount = group.items("members").size,
        createdDate = runCatching {
            val ts = group.optLong("created_at")
            if (ts > 0) java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("id", "ID")).format(java.util.Date(ts * 1000))
            else group.optString("created_at").takeIf { it.isNotBlank() && it != "null" }?.take(10) ?: "Kelompok Aktif"
        }.getOrDefault("Kelompok Aktif"),
        isOwner = group.optString("owner_id") == userId,
        showBottomBar = showBottomBar)
}

@Composable
fun ConnectedMembersScreen(group: JSONObject, userId: String, onBack: () -> Unit, onInvite: () -> Unit = {}, onTransferOwnership: () -> Unit = {}, onRemove: (String) -> Unit) {
    val ownerId = group.optString("owner_id")
    val isCurrentUserOwner = ownerId == userId
    val memberList = group.items("members").map { m ->
        val mid = m.optString("id")
        val isSelf = mid == userId
        val isOwner = if (ownerId.isNotBlank()) mid == ownerId else m.optString("role").equals("owner", ignoreCase = true)
        val displayName = if (isSelf) "${m.optString("name", "User")} (Kamu)" else m.optString("name", "User")
        Pair(displayName, if (isOwner) "Owner" else "Member")
    }

    GroupMembersScreen(
        members = memberList,
        onRemoveMember = { name ->
            val target = group.items("members").firstOrNull {
                val clean = name.replace(" (Kamu)", "")
                it.optString("name") == clean
            }
            if (target != null) onRemove(target.optString("id"))
        },
        onNavigateBack = onBack,
        onNavigateToInvite = onInvite,
        onNavigateToTransferOwnership = onTransferOwnership,
        canManageMembers = isCurrentUserOwner
    )
}

@Composable
fun ConnectedInviteScreen(link: String, onBack: () -> Unit, onGenerate: () -> Unit, onShare: () -> Unit, onCopy: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    var copied by remember(link) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3ED))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF2E4841),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "Invite Link",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Invite Link Kelompok",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF1F2925)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Bagikan link di bawah untuk mengundang teman bergabung ke kelompok belajar Anda.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF7A8680),
                        lineHeight = 17.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (link.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF7F5F0),
                            border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = link,
                                    fontSize = 12.sp,
                                    color = Color(0xFF333333),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { copied = true; onCopy() },
                                    color = if (copied) Color(0xFF3F6B43) else Color(0xFF4F7366)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Salin",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (copied) "Tersalin!" else "Salin",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onShare,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Bagikan Link Undangan", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "Belum ada link undangan aktif. Buat link baru agar temanmu bisa bergabung.",
                            fontSize = 12.5.sp,
                            color = Color(0xFF5C5648)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { confirm = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF4F7366))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF2E4841), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buat Link Baru", color = Color(0xFF2E4841), fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Text(
                    text = "Link berlaku hingga owner membuat link baru. Bagikan hanya kepada anggota yang ingin kamu undang ke kelompok.",
                    fontSize = 12.sp,
                    color = Color(0xFF5C5648),
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Ganti link undangan?") },
        text = { Text("Link sebelumnya akan langsung tidak berlaku.") },
        confirmButton = { TextButton(onClick = { confirm = false; onGenerate() }) { Text("Buat Link") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } })
}

@Composable
fun ConnectedTaskEditor(task: JSONObject, group: JSONObject?, userId: String, onBack: () -> Unit,
                        onSave: (JSONObject, String?, String?) -> Unit, onOpenAttachment: (String) -> Unit,
                        onDelete: () -> Unit,
                        localAttachment: JSONObject? = null,
                        localAttachments: List<JSONObject> = emptyList(),
                        onPreviewAttachment: ((String?, Long, String?) -> Unit)? = null,
                        onSaveMulti: ((JSONObject, List<TaskAttachmentItem>) -> Unit)? = null,
                        onDeleteLocalAttachment: ((String) -> Unit)? = null,
                        onDeleteServerAttachment: ((String, String) -> Unit)? = null,
                        historyEntries: List<TaskHistoryEntry> = emptyList(),
                        onAddHistory: ((String, String) -> Unit)? = null,
                        onDeleteHistory: ((String) -> Unit)? = null,
                        taskWarnings: List<JSONObject> = emptyList(),
                        onSendWarning: ((targetUserIds: List<String>, message: String) -> Unit)? = null,
                        onReviewGroupTask: ((action: String, leaderNote: String?) -> Unit)? = null) {
    val taskIdKey = task.optString("id")
    val serverProgress = TaskProgressUtils.clampProgress(
        task.optInt("progress", if (task.optString("status") == "Done") 100 else 0)
    )
    val serverApprovalStatus = task.optString("approval_status", "none").lowercase().ifBlank { "none" }
    val serverLeaderNote = task.optString("leader_note")
    val submittedByName = task.optString("submitted_by_name")

    var status by rememberSaveable(taskIdKey) { mutableStateOf(task.optString("status", "To Do").ifBlank { "To Do" }) }
    var progress by rememberSaveable(taskIdKey) { mutableIntStateOf(serverProgress) }
    var leaderNote by rememberSaveable(taskIdKey) { mutableStateOf(serverLeaderNote) }
    var deadline by rememberSaveable(taskIdKey) { mutableStateOf(task.optString("deadline")) }
    var reminderOffsets by remember(taskIdKey) {
        mutableStateOf(TaskProgressUtils.parseReminderOffsets(task.optString("reminder_offsets")))
    }
    var description by rememberSaveable(taskIdKey) { mutableStateOf(task.optString("description")) }
    var notes by rememberSaveable(taskIdKey) { mutableStateOf(task.optString("notes")) }
    val savedAssignees = task.strings("assigneeIds")
    val initialAssignees = savedAssignees.ifEmpty {
        if (userId.isNotBlank()) listOf(userId) else emptyList()
    }
    var assignees by rememberSaveable(taskIdKey) { mutableStateOf(initialAssignees) }
    var queuedAttachments by remember(taskIdKey) { mutableStateOf<List<TaskAttachmentItem>>(emptyList()) }
    var checkingAttachment by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showAddHistoryDialog by remember { mutableStateOf(false) }
    var showWarnDialog by remember { mutableStateOf(false) }
    var showDenyDialog by remember { mutableStateOf(false) }
    var denyReasonText by remember(taskIdKey) { mutableStateOf(serverLeaderNote) }

    LaunchedEffect(taskIdKey, serverProgress, serverApprovalStatus, serverLeaderNote) {
        progress = serverProgress
        status = task.optString("status", "To Do").ifBlank { "To Do" }
        leaderNote = serverLeaderNote
        denyReasonText = serverLeaderNote
    }

    val createdBy = task.optString("created_by")
    val isGroupOwner = group != null && group.optString("owner_id") == userId
    val isAssignee = userId.isNotBlank() && userId in savedAssignees
    val isApproved = group != null && serverApprovalStatus == "approved"
    // Ketua Kelompok (Owner) memegang kendali metadata, deadline, pembagian tugas, Note Ketua, review Accept/Deny/Batal, hapus & kirim warn.
    val canManageTask = if (group == null) {
        createdBy.isBlank() || createdBy == userId
    } else {
        isGroupOwner
    }
    // HANYA anggota (atau ketua jika ikut ditugaskan) yang bisa mengubah progres bar & mengunggah dokumentasi.
    val canEditProgressAndDocs = if (group == null) {
        canManageTask
    } else {
        isAssignee
    }
    val canChangeProgressAndDocs = canEditProgressAndDocs && !isApproved
    val effectiveDone = if (group != null) progress == 100 else status == "Done"
    val deadlineText = com.jadwalstudio.app.utils.TaskDateUtils.formatDeadlineBadge(
        deadline,
        completed = effectiveDone
    )
    val isDeadlineOverdue = com.jadwalstudio.app.utils.TaskDateUtils.isOverdue(
        deadline,
        completed = effectiveDone
    )
    val canSave = (group == null || assignees.isNotEmpty() || group.items("members").isEmpty()) &&
        !checkingAttachment && (canManageTask || canChangeProgressAndDocs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3ED))
    ) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color(0xFF2E4841),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Detail Tugas",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF2E4841)
                    )
                }
                if (canManageTask) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Hapus Tugas",
                            tint = Color(0xFFD9534F),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val subj = task.optString("subject")
                        if (subj.isNotBlank()) {
                            Surface(color = Color(0xFFE8EFEA), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = subj,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E4841),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            color = if (group != null) Color(0xFFF0ECE5) else Color(0xFFF3EFE6),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (group != null) group.optString("name", "Kelompok") else "Individu",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF5C5648),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = task.optString("title", "Tugas"),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF1F2925)
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (isDeadlineOverdue) Color(0xFFD9534F) else Color(0xFF5C5648),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = deadlineText,
                            fontSize = 12.5.sp,
                            color = if (isDeadlineOverdue) Color(0xFFD9534F) else Color(0xFF5C5648),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (taskWarnings.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFDECEC),
                    border = BorderStroke(1.dp, Color(0xFFF5B7B1))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFB91C1C),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Peringatan Ketua Kelompok (${taskWarnings.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB91C1C)
                            )
                        }
                        taskWarnings.take(3).forEach { w ->
                            Text(
                                text = "• ${w.optString("sender_name", "Ketua")}: ${w.optString("message")}",
                                fontSize = 12.sp,
                                color = Color(0xFF7F1D1D)
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (group != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progres Pengerjaan",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E4841)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                val progLabel = TaskProgressUtils.statusLabelForProgress(progress)
                                val (pillBg, pillFg) = when {
                                    progress == 100 -> Color(0xFFCEE7D0) to Color(0xFF2E5C34)
                                    progress > 0 -> Color(0xFFFCEFD2) to Color(0xFF9E7019)
                                    else -> Color(0xFFF0ECE5) to Color(0xFF5C5648)
                                }
                                Surface(color = pillBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "$progress% • $progLabel",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = pillFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                if (serverApprovalStatus != "none") {
                                    val (revBg, revFg) = when (serverApprovalStatus) {
                                        "approved" -> Color(0xFFCEE7D0) to Color(0xFF2E5C34)
                                        "pending" -> Color(0xFFFFF0CE) to Color(0xFF9E6408)
                                        else -> Color(0xFFFDECEC) to Color(0xFFB91C1C)
                                    }
                                    Surface(color = revBg, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = TaskProgressUtils.approvalLabel(serverApprovalStatus),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = revFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Slider(
                            value = progress.toFloat(),
                            onValueChange = { if (canChangeProgressAndDocs) progress = it.toInt().coerceIn(0, 100) },
                            valueRange = 0f..100f,
                            enabled = canChangeProgressAndDocs,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF4F7366),
                                activeTrackColor = Color(0xFF4F7366),
                                inactiveTrackColor = Color(0xFFE5E0D3),
                                disabledThumbColor = Color(0xFF9EABA4),
                                disabledActiveTrackColor = Color(0xFF9EABA4)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isApproved) {
                            Text(
                                text = "Tugas berstatus Diterima (Approve) oleh Ketua. Progres terkunci kecuali Ketua menekan Batal.",
                                fontSize = 11.5.sp,
                                color = Color(0xFF2E5C34)
                            )
                        } else if (!canEditProgressAndDocs) {
                            Text(
                                text = "Hanya anggota yang ditugaskan pada tugas ini yang dapat menggeser progres bar atau mengunggah dokumentasi.",
                                fontSize = 11.5.sp,
                                color = Color(0xFF7A8680)
                            )
                        } else if (progress == 100 && serverApprovalStatus != "pending") {
                            Text(
                                text = "Tekan \"Simpan Perubahan\" di bawah untuk mengirim status Pending & notifikasi ke Ketua.",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF9E6408)
                            )
                        }
                    } else {
                        Text(
                            text = "Status Pengerjaan",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E4841)
                        )
                        val statusOptions = listOf("To Do", "In Progress", "Review", "Done")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            statusOptions.forEach { option ->
                                val selected = status == option
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .let { m -> if (canManageTask) m.clickable { status = option } else m },
                                    color = if (selected) Color(0xFF4F7366) else Color(0xFFF5F3ED),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) Color(0xFF4F7366) else Color(0xFFE5E0D3))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = option,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else Color(0xFF444444),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(if (group != null && !canManageTask) "Deskripsi tugas (dikelola Ketua Kelompok)" else "Deskripsi tugas") },
                        readOnly = !canManageTask,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF4F7366),
                            unfocusedBorderColor = Color(0xFFD6CEBF)
                        )
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan / Tautan (URL)") },
                        placeholder = { Text("Tulis catatan atau tempel link Google Drive/dokumen") },
                        readOnly = !canChangeProgressAndDocs,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF4F7366),
                            unfocusedBorderColor = Color(0xFFD6CEBF)
                        )
                    )
                    if (canManageTask) {
                        TaskDeadlinePickerField(
                            deadline = deadline,
                            onDeadlineChange = { deadline = it }
                        )
                        ReminderPickerField(
                            selectedOffsetsMinutes = reminderOffsets,
                            onOffsetsChange = { reminderOffsets = it },
                            title = "Ingatkan Saya Dalam..."
                        )
                    }
                }
            }

            if (group != null) {
                // Kartu Persetujuan Ketua (Accept / Deny / Batal) & Note Ketua
                val showReviewCard = isGroupOwner ||
                    serverApprovalStatus != "none" ||
                    leaderNote.isNotBlank()
                if (showReviewCard) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(
                            1.dp,
                            when (serverApprovalStatus) {
                                "rejected" -> Color(0xFFE7A9A6)
                                "approved" -> Color(0xFFB7D6C1)
                                "pending" -> Color(0xFFE7C58B)
                                else -> Color(0xFFE5E0D3)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Review & Note Ketua",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E4841)
                                )
                                if (serverApprovalStatus != "none") {
                                    val (revBg, revFg) = when (serverApprovalStatus) {
                                        "approved" -> Color(0xFFCEE7D0) to Color(0xFF2E5C34)
                                        "pending" -> Color(0xFFFFF0CE) to Color(0xFF9E6408)
                                        else -> Color(0xFFFDECEC) to Color(0xFFB91C1C)
                                    }
                                    Surface(color = revBg, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = TaskProgressUtils.approvalLabel(serverApprovalStatus),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = revFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (serverApprovalStatus == "pending") {
                                Text(
                                    text = "Tugas mencapai 100% (Pending)${if (submittedByName.isNotBlank()) " oleh $submittedByName" else ""}. Menunggu keputusan Ketua.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF9E6408)
                                )
                            } else if (serverApprovalStatus == "approved") {
                                Text(
                                    text = "Tugas telah diterima (Approved) oleh Ketua.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E5C34)
                                )
                            } else if (serverApprovalStatus == "rejected") {
                                Text(
                                    text = "Tugas ditolak Ketua dan progres turun ke 0%. Periksa Note Ketua di bawah untuk perbaikan.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFB91C1C)
                                )
                            }

                            OutlinedTextField(
                                value = leaderNote,
                                onValueChange = { if (isGroupOwner) leaderNote = it },
                                label = {
                                    Text(if (isGroupOwner) "Note Ketua (dapat dilihat semua anggota)" else "Note Ketua (hanya lihat)")
                                },
                                placeholder = {
                                    Text(
                                        if (isGroupOwner) "Tulis arahan, koreksi kesalahan, atau catatan review..."
                                        else "Belum ada catatan dari Ketua"
                                    )
                                },
                                readOnly = !isGroupOwner,
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4F7366),
                                    unfocusedBorderColor = Color(0xFFD6CEBF)
                                )
                            )

                            if (isGroupOwner && onReviewGroupTask != null) {
                                if (leaderNote != serverLeaderNote) {
                                    OutlinedButton(
                                        onClick = { onReviewGroupTask("note", leaderNote) },
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFF4F7366)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4F7366))
                                    ) {
                                        Text("Simpan Note Ketua", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                when (serverApprovalStatus) {
                                    "pending" -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = { onReviewGroupTask("accept", leaderNote) },
                                                modifier = Modifier.weight(1f).height(42.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E6B47))
                                            ) {
                                                Text("Accept", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    denyReasonText = leaderNote
                                                    showDenyDialog = true
                                                },
                                                modifier = Modifier.weight(1f).height(42.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFD9534F)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD9534F))
                                            ) {
                                                Text("Deny", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    "approved" -> {
                                        OutlinedButton(
                                            onClick = { onReviewGroupTask("cancel", leaderNote) },
                                            modifier = Modifier.fillMaxWidth().height(42.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, Color(0xFFC27A1A)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF9E6408))
                                        ) {
                                            Text("Batal (Kembalikan ke Pending)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (canManageTask) "Ditugaskan Kepada" else "Ditugaskan Kepada (diatur Ketua Kelompok)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E4841)
                        )
                        Spacer(Modifier.height(6.dp))
                        group.items("members").forEach { member ->
                            val id = member.optString("id")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(id in assignees, { checked -> assignees = if (checked) assignees + id else assignees - id }, enabled = canManageTask)
                                Text(member.optString("name", "Anggota"), modifier = Modifier.weight(1f), color = Color(0xFF2D312E))
                            }
                        }
                        val warnableCount = group.items("members").count {
                            it.optString("id") in savedAssignees && it.optString("id") != userId
                        }
                        if (isGroupOwner && onSendWarning != null && warnableCount > 0) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { showWarnDialog = true },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFD9534F)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD9534F))
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kirim Peringatan (Warn) ke Anggota", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (historyEntries.isNotEmpty() || (canChangeProgressAndDocs && onAddHistory != null)) {
                TaskTrackHistoryCard(
                    entries = historyEntries,
                    canEdit = canChangeProgressAndDocs && onAddHistory != null,
                    onClickUpdate = { showAddHistoryDialog = true },
                    onDeleteEntry = if (canChangeProgressAndDocs && onDeleteHistory != null) onDeleteHistory else null
                )
            }

            val savedLocalList = if (localAttachments.isNotEmpty()) localAttachments else listOfNotNull(localAttachment)
            val serverAtts = task.items("attachments")
            val serverIds = serverAtts.map { it.optString("id") }.filter { it.isNotBlank() }.toSet()
            serverAtts.forEach { file ->
                val fileId = file.optString("id")
                val storagePath = file.optString("storage_path")
                val matchedLocal = savedLocalList.firstOrNull { it.optString("id") == fileId }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFFD2E2D9), RoundedCornerShape(14.dp))
                        .clickable {
                            if (matchedLocal != null && onPreviewAttachment != null) {
                                onPreviewAttachment(
                                    file.optString("name"),
                                    file.optLong("size", 0L),
                                    matchedLocal.optString("fileUri").takeIf { it.isNotBlank() }
                                )
                            } else {
                                onOpenAttachment(fileId)
                            }
                        },
                    color = Color(0xFFE8EFEA),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = Color(0xFF2E4841), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(file.optString("name", "Lampiran"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2E4841), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = Color(0xFF4F7366), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (matchedLocal != null && onPreviewAttachment != null) "Pratinjau" else "Buka",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4F7366)
                            )
                            if (canChangeProgressAndDocs && onDeleteServerAttachment != null && fileId.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = { onDeleteServerAttachment(fileId, storagePath) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Hapus lampiran",
                                        tint = Color(0xFFB04A4A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val unsyncedLocalList = savedLocalList.filter { it.optString("id") !in serverIds }
            if (unsyncedLocalList.isNotEmpty()) {
                unsyncedLocalList.forEach { localItem ->
                    val localAttId = localItem.optString("id")
                    val localName = localItem.optString("name", "Lampiran Tugas")
                    val localSize = localItem.optLong("size", 0L)
                    val localUri = localItem.optString("fileUri").takeIf { it.isNotBlank() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFD2E2D9), RoundedCornerShape(14.dp))
                            .clickable { onPreviewAttachment?.invoke(localName, localSize, localUri) ?: onOpenAttachment(localAttId.ifBlank { taskIdKey }) },
                        color = Color(0xFFE8EFEA),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = Color(0xFF2E4841), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(localName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2E4841), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Visibility, contentDescription = null, tint = Color(0xFF4F7366), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pratinjau", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4F7366))
                                if (canChangeProgressAndDocs && onDeleteLocalAttachment != null && localAttId.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    IconButton(
                                        onClick = { onDeleteLocalAttachment(localAttId) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Hapus lampiran",
                                            tint = Color(0xFFB04A4A),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (canChangeProgressAndDocs) {
                TaskAttachmentPicker(
                    attachments = queuedAttachments,
                    onChecking = { checkingAttachment = it },
                    onAddAttachments = { added ->
                        val existingUris = queuedAttachments.mapNotNull { it.uri }.toSet()
                        queuedAttachments = queuedAttachments + added.filter { it.uri !in existingUris }
                    },
                    onRemoveAttachment = { item ->
                        queuedAttachments = queuedAttachments.filterNot { it.id == item.id && it.uri == item.uri }
                    },
                    onPreviewItem = if (onPreviewAttachment != null) {
                        { item -> onPreviewAttachment(item.name, item.sizeBytes, item.uri) }
                    } else null
                )
            }
            if (canManageTask || canChangeProgressAndDocs) {
                Button(
                    onClick = {
                        val payload = JSONObject()
                        if (group != null) {
                            if (canChangeProgressAndDocs) {
                                payload.put("progress", progress)
                                payload.put("status", TaskProgressUtils.dbStatusForProgress(progress))
                                payload.put("notes", notes)
                                if (progress == 100) {
                                    payload.put("approvalStatus", "pending")
                                    payload.put("submittedBy", userId)
                                } else {
                                    payload.put("approvalStatus", "none")
                                }
                            }
                        } else {
                            payload.put("status", status)
                            payload.put("progress", if (status == "Done") 100 else if (status == "To Do") 0 else 50)
                            payload.put("notes", notes)
                        }
                        if (canManageTask) {
                            val normalizedDeadline = if (deadline.isNotBlank()) {
                                runCatching { com.jadwalstudio.app.utils.TaskDateUtils.normalizeDeadline(deadline) }.getOrNull()
                            } else null
                            payload.put("description", description)
                            payload.put("reminderOffsets", TaskProgressUtils.formatReminderOffsets(reminderOffsets))
                            if (group != null) {
                                payload.put("assigneeIds", org.json.JSONArray(assignees.toList()))
                                payload.put("leaderNote", leaderNote)
                            }
                            if (!normalizedDeadline.isNullOrBlank()) payload.put("deadline", normalizedDeadline)
                        }
                        val docsToUpload = if (canChangeProgressAndDocs) queuedAttachments else emptyList()
                        if (onSaveMulti != null) {
                            onSaveMulti(payload, docsToUpload)
                        } else {
                            val first = docsToUpload.firstOrNull()
                            onSave(payload, first?.uri, first?.name)
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4F7366),
                        contentColor = Color.White
                    )
                ) {
                    Text("Simpan Perubahan", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    text = "Mode Lihat Saja. Progres bar dan unggah dokumentasi hanya tersedia untuk anggota yang ditugaskan.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF5C5648)
                )
            }
        }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Hapus tugas?") },
        text = { Text("Tugas dan seluruh lampirannya akan dihapus.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Hapus", color = Color(0xFFD9534F)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } })

    if (showWarnDialog && onSendWarning != null && group != null) {
        val assigneeMembers = group.items("members").filter {
            it.optString("id") in savedAssignees && it.optString("id") != userId
        }
        var warnTargets by remember(taskIdKey) { mutableStateOf(assigneeMembers.map { it.optString("id") }) }
        var warnText by remember { mutableStateOf("Deadline sudah dekat, mohon segera update progres tugas.") }
        AlertDialog(
            onDismissRequest = { showWarnDialog = false },
            title = { Text("Kirim Peringatan ke Anggota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Penerima (yang ditugaskan):", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    assigneeMembers.forEach { m ->
                        val mid = m.optString("id")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = mid in warnTargets, onCheckedChange = { c -> warnTargets = if (c) warnTargets + mid else warnTargets - mid })
                            Text(m.optString("name", "Anggota"), fontSize = 13.sp)
                        }
                    }
                    OutlinedTextField(
                        value = warnText,
                        onValueChange = { warnText = it },
                        label = { Text("Pesan Peringatan") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = warnTargets.isNotEmpty() && warnText.isNotBlank(),
                    onClick = {
                        showWarnDialog = false
                        onSendWarning(warnTargets, warnText.trim())
                    }
                ) { Text("Kirim Warn", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showWarnDialog = false }) { Text("Batal") } }
        )
    }

    if (showDenyDialog && onReviewGroupTask != null && group != null) {
        AlertDialog(
            onDismissRequest = { showDenyDialog = false },
            title = { Text("Tolak Tugas (Deny)?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Progres tugas akan dikembalikan ke 0% (Belum dikerjakan) dan anggota akan menerima notifikasi.",
                        fontSize = 12.5.sp
                    )
                    OutlinedTextField(
                        value = denyReasonText,
                        onValueChange = { denyReasonText = it },
                        label = { Text("Note Ketua (Alasan / Perbaikan)") },
                        placeholder = { Text("Jelaskan bagian yang salah dan perlu diperbaiki...") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDenyDialog = false
                        leaderNote = denyReasonText.trim()
                        onReviewGroupTask("deny", denyReasonText.trim())
                    }
                ) { Text("Tolak (Deny)", color = Color(0xFFD9534F), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDenyDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showAddHistoryDialog && onAddHistory != null) {
        UpdateTaskHistoryDialog(
            onDismiss = { showAddHistoryDialog = false },
            onSave = { histTitle, histDate ->
                onAddHistory(histTitle, histDate)
                showAddHistoryDialog = false
            }
        )
    }
}

@Composable
private fun TaskTrackHistoryCard(
    entries: List<TaskHistoryEntry>,
    canEdit: Boolean,
    onClickUpdate: () -> Unit,
    onDeleteEntry: ((String) -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE5E0D3))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF1F2925)
                )
                if (canEdit) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(15.dp))
                            .clickable(onClick = onClickUpdate),
                        shape = RoundedCornerShape(15.dp),
                        color = Color(0xFFE8EFEA),
                        border = BorderStroke(1.dp, Color(0xFFC7DCD0))
                    ) {
                        Text(
                            text = "+ Update History",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E4841),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            entries.forEachIndexed { idx, entry ->
                val isFirst = idx == 0
                val isLast = idx == entries.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .fillMaxHeight()
                    ) {
                        if (!isFirst) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(14.dp)
                                    .align(Alignment.TopCenter)
                                    .background(Color(0xFFCBCFC9))
                            )
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .padding(top = 14.dp)
                                    .align(Alignment.TopCenter)
                                    .background(Color(0xFFCBCFC9))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.TopCenter)
                                .clip(CircleShape)
                                .background(Color(0xFF4F7366)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 2.dp, bottom = if (isLast) 4.dp else 20.dp)
                    ) {
                        Text(
                            text = entry.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF1F2925)
                        )
                        if (entry.dateLabel.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = entry.dateLabel,
                                fontSize = 12.sp,
                                color = Color(0xFF757D78)
                            )
                        }
                    }

                    if (canEdit && onDeleteEntry != null && entry.id != "origin") {
                        IconButton(
                            onClick = { onDeleteEntry(entry.id) },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Hapus riwayat",
                                tint = Color(0xFF8A928E),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateTaskHistoryDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, dateLabel: String) -> Unit
) {
    val defaultDate = remember {
        java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale("id", "ID")).format(java.util.Date())
    }
    var progressTitle by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(defaultDate) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE5E0D3))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Update Track History",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tambahkan catatan progres pengerjaan tugas secara manual ke timeline history.",
                    fontSize = 12.sp,
                    color = Color(0xFF636B66)
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = progressTitle,
                    onValueChange = { progressTitle = it; errorMessage = null },
                    label = { Text("Keterangan Progres") },
                    placeholder = { Text("Contoh: Menyelesaikan revisi daftar pustaka") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4F7366),
                        unfocusedBorderColor = Color(0xFFD6CEBF)
                    )
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Tanggal") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = Color(0xFF4F7366),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4F7366),
                        unfocusedBorderColor = Color(0xFFD6CEBF)
                    )
                )

                if (errorMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        fontSize = 12.sp,
                        color = Color(0xFFD9534F)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        val trimmed = progressTitle.trim()
                        if (trimmed.isBlank()) {
                            errorMessage = "Keterangan progres tidak boleh kosong."
                        } else {
                            onSave(trimmed, dateLabel.trim().ifBlank { defaultDate })
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4F7366),
                        contentColor = Color.White
                    )
                ) {
                    Text("Simpan ke History", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF0ECE5),
                        contentColor = Color(0xFF5C5648)
                    )
                ) {
                    Text("Batal", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
