package com.jadwalstudio.app.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.jadwalstudio.app.data.items
import com.jadwalstudio.app.data.strings
import com.jadwalstudio.app.data.json
import com.jadwalstudio.app.ui.theme.BgCream
import org.json.JSONObject

@Composable
fun StudioPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(BgCream).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun GroupHubScreen(groups: List<JSONObject>, onBack: () -> Unit, onCreate: () -> Unit,
                   onOpen: (String) -> Unit, onJoin: (String) -> Unit, initialInvite: String = "") {
    var code by remember(initialInvite) { mutableStateOf(initialInvite) }
    StudioPage("Tugas Kelompok", onBack) {
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("Buat Kelompok") }
        OutlinedTextField(code, { code = it }, label = { Text("Link atau kode undangan") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { onJoin(code.trim()) }, enabled = code.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Gabung Kelompok") }
        if (groups.isEmpty()) Text("Belum ada kelompok. Buat kelompok atau bergabung lewat undangan.")
        groups.forEach { group ->
            Card(onClick = { onOpen(group.getString("id")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(group.getString("name"), style = MaterialTheme.typography.titleMedium)
                    Text("${group.items("members").size} anggota", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun ConnectedGroupDetail(group: JSONObject, tasks: List<JSONObject>, userId: String, onBack: () -> Unit,
                         onAddTask: () -> Unit, onTask: (String) -> Unit, onMembers: () -> Unit,
                         onInvite: () -> Unit, onLogs: () -> Unit,
                         onTransferOwnership: () -> Unit = {},
                         onDashboard: () -> Unit = {}, onTasks: () -> Unit = {}, onSchedule: () -> Unit = {},
                         showBottomBar: Boolean = true) {
    val owner = group.items("members").firstOrNull { it.optString("id") == group.optString("owner_id") }
    GroupDetailScreen(
        groupName = group.optString("name", "Kelompok"),
        tasks = tasks.map { GroupTaskItem(it.optString("id"), it.optString("title"), it.optString("deadline"), it.optString("status")) },
        onNavigateBack = onBack, onNavigateToMembers = onMembers, onNavigateToInviteLink = onInvite,
        onNavigateToLogs = onLogs, onNavigateToTransferOwnership = onTransferOwnership,
        onNavigateToDashboard = onDashboard, onNavigateToTasks = onTasks,
        onNavigateToSchedule = onSchedule, onAddTask = onAddTask, onOpenTask = onTask,
        ownerName = owner?.optString("name") ?: "", memberCount = group.items("members").size,
        createdDate = runCatching {
            val ts = group.optLong("created_at")
            if (ts > 0) java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("id", "ID")).format(java.util.Date(ts * 1000))
            else group.optString("created_at", "28 Agustus 2026")
        }.getOrDefault("28 Agustus 2026"),
        isOwner = group.optString("owner_id") == userId,
        showBottomBar = showBottomBar)
}

@Composable
fun ConnectedMembersScreen(group: JSONObject, userId: String, onBack: () -> Unit, onInvite: () -> Unit = {}, onTransferOwnership: () -> Unit = {}, onRemove: (String) -> Unit) {
    val memberList = group.items("members").map { m ->
        val isSelf = m.optString("id") == userId
        val isOwner = m.optString("role").equals("owner", ignoreCase = true) || group.optString("owner_id") == m.optString("id")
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
        onNavigateToTransferOwnership = onTransferOwnership
    )
}

@Composable
fun ConnectedInviteScreen(link: String, onBack: () -> Unit, onGenerate: () -> Unit, onShare: () -> Unit, onCopy: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    StudioPage("Link Undangan", onBack) {
        Text("Link berlaku hingga owner membuat link baru. Hanya anggota yang bergabung dengan undangan valid dapat membuka kelompok.")
        if (link.isNotBlank()) {
            OutlinedTextField(link, {}, readOnly = true, modifier = Modifier.fillMaxWidth(), label = { Text("Link aktif") })
            Button(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Bagikan Link") }
            OutlinedButton(onClick = onCopy, modifier = Modifier.fillMaxWidth()) { Text("Salin Link") }
        } else Text("Buat link undangan baru untuk dibagikan. Link lama tetap berlaku sampai kamu menggantinya.")
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Buat Link Baru") }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Ganti link undangan?") },
        text = { Text("Link sebelumnya akan langsung tidak berlaku.") },
        confirmButton = { TextButton(onClick = { confirm = false; onGenerate() }) { Text("Buat Link") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } })
}

@Composable
fun ConnectedTaskEditor(task: JSONObject, group: JSONObject?, userId: String, onBack: () -> Unit,
                        onSave: (JSONObject, String?, String?) -> Unit, onOpenAttachment: (String) -> Unit,
                        onDelete: () -> Unit) {
    var status by rememberSaveable(task.getString("id")) { mutableStateOf(task.getString("status")) }
    var description by rememberSaveable(task.getString("id")) { mutableStateOf(task.optString("description")) }
    var notes by rememberSaveable(task.getString("id")) { mutableStateOf(task.optString("notes")) }
    var assignees by rememberSaveable(task.getString("id")) { mutableStateOf(task.strings("assigneeIds").toList()) }
    var attachment by rememberSaveable { mutableStateOf<String?>(null) }
    var attachmentName by rememberSaveable { mutableStateOf<String?>(null) }
    var checkingAttachment by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val canEdit = task.getString("created_by") == userId || group?.optString("owner_id") == userId || userId in task.strings("assigneeIds")
    StudioPage("Detail Tugas", onBack) {
        Text(task.getString("title"), style = MaterialTheme.typography.headlineSmall)
        Text(task.getString("subject"), style = MaterialTheme.typography.bodyMedium)
        Text(com.jadwalstudio.app.utils.TaskDateUtils.getDueStatusLabel(task.optString("deadline"), completed = task.getString("status") == "Done"))
        Text("Status", style = MaterialTheme.typography.titleMedium)
        listOf("To Do", "In Progress", "Review", "Done").forEach { option ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = status == option, onClick = { status = option }, enabled = canEdit)
                Text(option)
            }
        }
        OutlinedTextField(description, { description = it }, label = { Text("Deskripsi tugas") }, readOnly = !canEdit, modifier = Modifier.fillMaxWidth(), minLines = 3)
        OutlinedTextField(notes, { notes = it }, label = { Text("Catatan pengerjaan") }, readOnly = !canEdit, modifier = Modifier.fillMaxWidth(), minLines = 3)
        if (group != null) {
            Text("Ditugaskan kepada", style = MaterialTheme.typography.titleMedium)
            group.items("members").forEach { member ->
                val id = member.getString("id")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(id in assignees, { checked -> assignees = if (checked) assignees + id else assignees - id }, enabled = canEdit)
                    Text(member.getString("name"), modifier = Modifier.weight(1f))
                }
            }
        }
        task.items("attachments").forEach { file ->
            OutlinedButton(onClick = { onOpenAttachment(file.getString("id")) }, modifier = Modifier.fillMaxWidth()) { Text(file.getString("name")) }
        }
        if (canEdit) {
            TaskAttachmentPicker(attachment, attachmentName, { uri, name -> attachment = uri; attachmentName = name }, onChecking = { checkingAttachment = it })
            Button(onClick = { onSave(json("status" to status, "description" to description, "notes" to notes, "assigneeIds" to assignees.toList()), attachment, attachmentName) },
                enabled = assignees.isNotEmpty() && !checkingAttachment, modifier = Modifier.fillMaxWidth()) { Text("SIMPAN PERUBAHAN") }
            TextButton(onClick = { confirmDelete = true }) { Text("Hapus Tugas", color = MaterialTheme.colorScheme.error) }
        } else Text("Kamu dapat melihat tugas ini. Perubahan tersedia untuk owner, pembuat, atau anggota yang ditugaskan.")
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Hapus tugas?") },
        text = { Text("Tugas dan seluruh lampirannya akan dihapus.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Hapus") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } })
}
