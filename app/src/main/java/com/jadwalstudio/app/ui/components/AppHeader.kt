package com.jadwalstudio.app.ui.components

import com.jadwalstudio.app.ui.theme.LoraFontFamily
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.TextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import com.jadwalstudio.app.BuildConfig
import com.jadwalstudio.app.notifications.AlertSeverity
import com.jadwalstudio.app.notifications.InAppReminderAlert
import com.jadwalstudio.app.notifications.ReminderCategory
import com.jadwalstudio.app.notifications.ReminderPreferences
import com.jadwalstudio.app.notifications.ReminderScheduler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jadwalstudio.app.R

data class HeaderUser(
    val name: String = "",
    val email: String = "",
    val role: String = "student",
    val identityNumber: String = "",
    val className: String = "",
    val onRefresh: () -> Unit = {},
    val photo: String = "",
    val onPhotoSelected: (android.net.Uri) -> Unit = {},
    val onCheckUpdate: () -> Unit = {},
    val notificationsReady: Boolean = false,
    val alerts: List<InAppReminderAlert> = emptyList(),
    val reminderPrefs: ReminderPreferences = ReminderPreferences(),
    val onUpdateReminderPrefs: (ReminderPreferences) -> Unit = {},
    val onSendTestNotification: () -> Unit = {},
    val onOpenTaskFromAlert: (String) -> Unit = {},
    val onOpenScheduleFromAlert: () -> Unit = {}
)
val LocalHeaderUser = androidx.compose.runtime.staticCompositionLocalOf { HeaderUser() }

val AppHeaderGreen = Color(0xFF4F7366)
private object AvatarBitmapCache {
    private var cachedKey: String = ""
    private var cachedBitmap: androidx.compose.ui.graphics.ImageBitmap? = null
    fun getOrDecode(photo: String): androidx.compose.ui.graphics.ImageBitmap? {
        if (photo.isBlank()) return null
        if (photo == cachedKey && cachedBitmap != null) return cachedBitmap
        val decoded = runCatching {
            val bytes = android.util.Base64.decode(photo, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
        cachedKey = photo
        cachedBitmap = decoded
        return decoded
    }
}

@Composable
fun AppHeader(
    modifier: Modifier = Modifier,
    avatarText: String = LocalHeaderUser.current.name.take(1).uppercase(),
    userName: String = LocalHeaderUser.current.name,
    userEmail: String = LocalHeaderUser.current.email,
    onLogout: () -> Unit = {},
    onAvatarClick: (() -> Unit)? = null
) {
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showNotificationsDialog by rememberSaveable { mutableStateOf(false) }
    val headerUser = LocalHeaderUser.current
    val photo = remember(headerUser.photo) { AvatarBitmapCache.getOrDecode(headerUser.photo) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            showProfileDialog = false
            headerUser.onPhotoSelected(uri)
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(AppHeaderGreen)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Logo & Brand JadwalStudio
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.logo_didalam_apk),
                    contentDescription = "Logo JadwalStudio",
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JadwalStudio",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.sp,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Personal planner",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (headerUser.notificationsReady) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { headerUser.onRefresh() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Sinkronkan Data",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                val alertCount = headerUser.alerts.size
                val hasCritical = headerUser.alerts.any {
                    it.severity == AlertSeverity.OVERDUE || it.severity == AlertSeverity.URGENT
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { showNotificationsDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifikasi",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                    if (alertCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 4.dp, end = 4.dp)
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(if (hasCritical) Color(0xFFD9534F) else Color(0xFFF29933)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (alertCount > 9) "9+" else alertCount.toString(),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
            // Avatar A dengan status dot hijau di LUAR circle
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        if (onAvatarClick != null) {
                            onAvatarClick()
                        } else {
                            showProfileDialog = true
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color(0xFFD9CFC4)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photo != null) Image(photo, "Foto profil", Modifier.size(36.dp), contentScale = ContentScale.Crop)
                    else Text(
                        text = avatarText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                }
            }
        }
    }

    if (showProfileDialog) {
        Dialog(
            onDismissRequest = { showProfileDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Color(0xFFE5E0D3), RoundedCornerShape(24.dp)),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROFIL AKUN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = AppHeaderGreen
                        )
                        IconButton(
                            onClick = { showProfileDialog = false },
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

                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDCE0D5))
                            .border(2.dp, AppHeaderGreen, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photo != null) {
                            Image(photo, "Foto profil", Modifier.size(92.dp), contentScale = ContentScale.Crop)
                        } else {
                            Text(
                                text = avatarText.ifBlank { "U" },
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LoraFontFamily,
                                color = Color(0xFF2E4841)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = userName.ifBlank { "Pengguna JadwalStudio" },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF2E4841)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = userEmail,
                        fontSize = 12.5.sp,
                        color = Color(0xFF6B706B)
                    )

                    val roleLabel = if (headerUser.role == "teacher") "Pengajar / Pembimbing" else "Pelajar / Pribadi"
                    val idBadge = headerUser.identityNumber.takeIf { it.isNotBlank() }?.let {
                        "${if (headerUser.role == "teacher") "NIP" else "NIS"} $it"
                    }
                    val identitySummary = listOfNotNull(
                        roleLabel,
                        headerUser.className.takeIf { it.isNotBlank() },
                        idBadge
                    ).joinToString(" • ")
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE8EFEA),
                        border = BorderStroke(1.dp, Color(0xFFC5D8CD))
                    ) {
                        Text(
                            text = identitySummary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2E4841),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { photoPicker.launch("image/*") },
                        color = Color(0xFFE8EFEA),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = Color(0xFF2E4841),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Ganti Foto Profil",
                                color = Color(0xFF2E4841),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = Color(0xFFE5E0D3), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(18.dp))

                    val refreshData = LocalHeaderUser.current.onRefresh
                    val checkUpdate = LocalHeaderUser.current.onCheckUpdate
                    Button(
                        onClick = {
                            showProfileDialog = false
                            refreshData()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppHeaderGreen)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Muat Ulang Data",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFE5E0D3), RoundedCornerShape(12.dp))
                            .clickable {
                                showProfileDialog = false
                                checkUpdate()
                            },
                        color = Color(0xFFFAF9F6),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowCircleUp,
                                    contentDescription = null,
                                    tint = Color(0xFF2E4841),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Cek Pembaruan Aplikasi",
                                    color = Color(0xFF2E4841),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE8EFEA)
                            ) {
                                val headerCtx = androidx.compose.ui.platform.LocalContext.current
                                val pkgVersionName = remember(headerCtx) {
                                    runCatching {
                                        headerCtx.packageManager.getPackageInfo(headerCtx.packageName, 0).versionName
                                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
                                }
                                Text(
                                    text = "v$pkgVersionName",
                                    color = Color(0xFF2E4841),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFF5C6C5), RoundedCornerShape(12.dp))
                            .clickable {
                                showProfileDialog = false
                                onLogout()
                            },
                        color = Color(0xFFFDF2F2),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Logout",
                                tint = Color(0xFFD9534F),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Keluar Akun (Logout)",
                                color = Color(0xFFD9534F),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { showProfileDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF0ECE5))
                    ) {
                        Text(
                            text = "Tutup",
                            color = Color(0xFF2E4841),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsDialog) {
        NotificationCenterDialog(
            alerts = headerUser.alerts,
            prefs = headerUser.reminderPrefs,
            onDismiss = { showNotificationsDialog = false },
            onUpdatePrefs = headerUser.onUpdateReminderPrefs,
            onSendTestNotification = headerUser.onSendTestNotification,
            onOpenTask = { id ->
                showNotificationsDialog = false
                headerUser.onOpenTaskFromAlert(id)
            },
            onOpenSchedule = {
                showNotificationsDialog = false
                headerUser.onOpenScheduleFromAlert()
            }
        )
    }
}

@Composable
private fun NotificationCenterDialog(
    alerts: List<InAppReminderAlert>,
    prefs: ReminderPreferences,
    onDismiss: () -> Unit,
    onUpdatePrefs: (ReminderPreferences) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenSchedule: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFFE5E0D3), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFAF9F6)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pusat Notifikasi",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = LoraFontFamily,
                            color = Color(0xFF2E4841)
                        )
                        Text(
                            text = "Pengingat H-3, H-1, 1 jam deadline & 15 menit kelas",
                            fontSize = 11.5.sp,
                            color = Color(0xFF6B706B)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xFF666666)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFE5E0D3))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Pengingat Aktif (${alerts.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E4841)
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (alerts.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                    ) {
                        Text(
                            text = "Semua aman. Belum ada deadline dekat, event besok, atau kelas dalam 24 jam.",
                            fontSize = 12.5.sp,
                            color = Color(0xFF5C5648),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        alerts.take(10).forEach { alert ->
                            val (accentBg, accentFg) = when (alert.severity) {
                                AlertSeverity.OVERDUE -> Color(0xFFFDECEC) to Color(0xFFB91C1C)
                                AlertSeverity.URGENT -> Color(0xFFFEF4E5) to Color(0xFFB45309)
                                AlertSeverity.UPCOMING -> Color(0xFFE8EFEA) to Color(0xFF2E4841)
                            }
                            val catIcon = when (alert.category) {
                                ReminderCategory.WARNING -> Icons.Default.Warning
                                ReminderCategory.CLASSROOM, ReminderCategory.TASK -> Icons.AutoMirrored.Filled.Assignment
                                ReminderCategory.SCHEDULE -> Icons.Default.Schedule
                                ReminderCategory.EVENT -> Icons.Default.Event
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (!alert.targetTaskId.isNullOrBlank()) {
                                            onOpenTask(alert.targetTaskId)
                                        } else if (alert.openScheduleTab) {
                                            onOpenSchedule()
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.size(34.dp),
                                        shape = CircleShape,
                                        color = accentBg
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = catIcon,
                                                contentDescription = null,
                                                tint = accentFg,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = alert.title,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1F2925),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (alert.subtitle.isNotBlank()) {
                                            Text(
                                                text = alert.subtitle,
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF5C5648),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accentBg
                                    ) {
                                        Text(
                                            text = alert.badgeText,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentFg,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Pengaturan Pengingat Otomatis",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E4841)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        ReminderToggleRow(
                            title = "Deadline Tugas",
                            subtitle = "H-3, H-1, 1 jam sebelum tenggat",
                            checked = prefs.taskRemindersEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(taskRemindersEnabled = it)) }
                        )
                        HorizontalDivider(color = Color(0xFFF0ECE5))
                        ReminderToggleRow(
                            title = "Jadwal Pelajaran",
                            subtitle = "15 menit sebelum pelajaran dimulai",
                            checked = prefs.scheduleRemindersEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(scheduleRemindersEnabled = it)) }
                        )
                        HorizontalDivider(color = Color(0xFFF0ECE5))
                        ReminderToggleRow(
                            title = "Event Kalender",
                            subtitle = "H-1 dan 1 jam sebelum acara",
                            checked = prefs.eventRemindersEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(eventRemindersEnabled = it)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val notifCtx = LocalContext.current
                val ignoringBatteryOpt = ReminderScheduler.isIgnoringBatteryOptimizations(notifCtx)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (ignoringBatteryOpt) Color(0xFFE9F3EC) else Color(0xFFFFF5E5),
                    border = BorderStroke(
                        1.dp,
                        if (ignoringBatteryOpt) Color(0xFFB7D6C1) else Color(0xFFE7C58B)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (ignoringBatteryOpt) {
                                "Notifikasi Luar Aplikasi Aktif"
                            } else {
                                "Aktifkan Notif Saat Aplikasi Ditutup"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (ignoringBatteryOpt) Color(0xFF28563A) else Color(0xFF92550A)
                        )
                        Text(
                            text = if (ignoringBatteryOpt) {
                                "Pembatasan baterai dimatikan. Pada HP OPPO/Realme/Xiaomi, pastikan juga \"Izinkan aktivitas latar belakang\" aktif di Info Aplikasi jika sering memakai Tutup Semua."
                            } else {
                                "HP OPPO/Realme/Xiaomi sering mematikan notifikasi setelah Tutup Semua di Recent Apps. Izinkan Tanpa Batas Baterai & Aktivitas Latar Belakang."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF4F5550)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!ignoringBatteryOpt) {
                                TextButton(
                                    onClick = { ReminderScheduler.openBatteryOptimizationPrompt(notifCtx) }
                                ) {
                                    Text(
                                        text = "Izinkan Baterai",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92550A)
                                    )
                                }
                            }
                            TextButton(
                                onClick = { ReminderScheduler.openAppInfoSettings(notifCtx) }
                            ) {
                                Text(
                                    text = "Info Aplikasi (Auto-Start)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E4841)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onSendTestNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                ) {
                    Text(
                        text = "Kirim Notifikasi Tes Sekarang",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1F2925)
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = Color(0xFF6B706B)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF4F7366),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCCCCCC)
            )
        )
    }
}
