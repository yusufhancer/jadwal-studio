package com.jadwalstudio.app.ui.screens

import com.jadwalstudio.app.ui.theme.LoraFontFamily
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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Model Member untuk Layar Transfer Ownership
data class TransferMemberItem(
    val userId: String,
    val name: String,
    val role: String = "member",
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val contributionPercent: Int = 0
)

/**
 * Screen Transfer Ownership Kelompok
 * 100% Sesuai FigCraft Node 1256 & PRD 1.5 Bagian 8b & 16.7
 */
@Composable
fun TransferOwnershipScreen(
    groupName: String = "Project Website Sekolah",
    members: List<TransferMemberItem> = emptyList(),
    currentUserId: String = "",
    onNavigateBack: () -> Unit = {},
    onTransferOwnership: (targetUserId: String, targetName: String) -> Unit = { _, _ -> },
    onDeleteGroup: () -> Unit = {}
) {
    // Anggota yang bisa dipilih menjadi owner baru (hanya member, bukan diri sendiri)
    val eligibleMembers = members.filter { it.userId != currentUserId && it.role.lowercase() != "owner" }

    var selectedMemberId by remember { mutableStateOf(eligibleMembers.firstOrNull()?.userId.orEmpty()) }
    var showConfirmTransferDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteGroupDialog by remember { mutableStateOf(false) }

    LaunchedEffect(eligibleMembers) {
        if (eligibleMembers.none { it.userId == selectedMemberId }) {
            selectedMemberId = eligibleMembers.firstOrNull()?.userId.orEmpty()
        }
    }

    val selectedMember = eligibleMembers.firstOrNull { it.userId == selectedMemberId }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F2EC))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header: Back Button + Judul "Kelola Kepemilikan" (FigCraft Node 1257)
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
                Column {
                    Text(
                        text = "Kelola Kepemilikan",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF2E4841)
                    )
                    Text(
                        text = groupName,
                        fontSize = 12.sp,
                        color = Color(0xFF7A877F)
                    )
                }
            }

            // CALLOUT WARNING BANNER (FigCraft Node 1261)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7E5)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF0E1B9))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "⚠️",
                        fontSize = 20.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sebagai Owner, mentransfer kepemilikan akan mengubah peranmu menjadi Member biasa. Tindakan ini tidak dapat dibatalkan secara sepihak.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF996619),
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // SECTION LABEL: PILIH OWNER BARU (FigCraft Node 1264)
            Text(
                text = "PILIH OWNER BARU (ANGGOTA AKTIF):",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A877F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            // LIST OF MEMBERS (FigCraft Node 1265, 1272, 1278)
            if (eligibleMembers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Belum Ada Anggota Lain",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2D473F)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Undang teman ke kelompokmu terlebih dahulu sebelum melakukan transfer kepemilikan.",
                            fontSize = 12.5.sp,
                            color = Color(0xFF7A877F),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    eligibleMembers.forEach { member ->
                        val isSelected = member.userId == selectedMemberId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedMemberId = member.userId },
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) Color(0xFF4E7266) else Color(0xFFE5E0D3)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Avatar Inisial Bulat
                                Surface(
                                    modifier = Modifier.size(42.dp),
                                    shape = CircleShape,
                                    color = if (isSelected) Color(0xFFDBE0D4) else Color(0xFFEFECE5)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = member.name.take(1).uppercase(),
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color(0xFF4E7266) else Color(0xFF7A877F)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // Info Nama & Kontribusi
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2D473F)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Member • Kontribusi: ${member.contributionPercent}% (${member.completedTasks}/${member.totalTasks} selesai)",
                                        fontSize = 12.sp,
                                        color = Color(0xFF7A877F)
                                    )
                                }

                                // Custom Radio Button (FigCraft Node 1270/1271)
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .border(
                                            2.dp,
                                            if (isSelected) Color(0xFF4E7266) else Color(0xFFC7C2B6),
                                            CircleShape
                                        )
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4E7266))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SUBMIT TRANSFER BUTTON (FigCraft Node 1284)
            val btnTitle = if (selectedMember != null) {
                "TRANSFER KE ${selectedMember.name.uppercase()}"
            } else {
                "TRANSFER KEPEMILIKAN"
            }
            Button(
                onClick = {
                    if (selectedMember != null) {
                        showConfirmTransferDialog = true
                    }
                },
                enabled = selectedMember != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4F7366),
                    disabledContainerColor = Color(0xFFC3CEC9)
                ),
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
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = btnTitle,
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // DIVIDER (FigCraft Node 1288)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFE4DFD2))
            )

            Spacer(modifier = Modifier.height(24.dp))

            // DANGER ZONE (OWNER ONLY) (FigCraft Node 1289)
            Text(
                text = "ZONA BERBAHAYA (OWNER ONLY)",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD8544F),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Menghapus kelompok akan menghapus seluruh tugas, dokumen evidence, dan event di kalender seluruh anggota secara permanen.",
                fontSize = 12.sp,
                color = Color(0xFF7A877F),
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // HAPUS KELOMPOK BUTTON (FigCraft Node 1291)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showConfirmDeleteGroupDialog = true },
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFD8544F))
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = Color(0xFFD8544F),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "HAPUS KELOMPOK PERMANEN",
                        color = Color(0xFFD8544F),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    // DIALOG KONFIRMASI TRANSFER
    if (showConfirmTransferDialog && selectedMember != null) {
        AlertDialog(
            onDismissRequest = { showConfirmTransferDialog = false },
            title = {
                Text(
                    text = "Konfirmasi Transfer Owner",
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E4841)
                )
            },
            text = {
                Text(
                    text = "Apakah kamu yakin ingin menyerahkan kepemilikan kelompok \"$groupName\" kepada ${selectedMember.name}?\n\nKamu akan menjadi Member biasa dan tidak dapat membatalkan tindakan ini secara sepihak.",
                    fontSize = 13.5.sp,
                    color = Color(0xFF333333),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmTransferDialog = false
                        onTransferOwnership(selectedMember.userId, selectedMember.name)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                ) {
                    Text("Ya, Transfer", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmTransferDialog = false }) {
                    Text("Batal", color = Color(0xFF7A877F))
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // DIALOG KONFIRMASI HAPUS KELOMPOK PERMANEN (PRD 1.5 Bagian 8b & BR-28)
    if (showConfirmDeleteGroupDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteGroupDialog = false },
            title = {
                Text(
                    text = "Hapus Kelompok Permanen?",
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8544F)
                )
            },
            text = {
                Text(
                    text = "Seluruh tugas, dokumen lampiran evidence, riwayat meeting, serta event kalender terkait kelompok \"$groupName\" akan dihapus secara permanen bagi semua anggota.\n\nTindakan ini TIDAK DAPAT dibatalkan.",
                    fontSize = 13.5.sp,
                    color = Color(0xFF333333),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteGroupDialog = false
                        onDeleteGroup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD8544F))
                ) {
                    Text("Hapus Permanen", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteGroupDialog = false }) {
                    Text("Batal", color = Color(0xFF7A877F))
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
}
