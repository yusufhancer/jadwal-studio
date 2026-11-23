package com.jadwalstudio.app.ui.components

import com.jadwalstudio.app.ui.theme.LoraFontFamily
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jadwalstudio.app.data.AppUpdate

@Composable
fun AppUpdateDialog(
    update: AppUpdate,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit,
    isDownloading: Boolean = false,
    downloadProgress: Float? = null,
    downloadError: String? = null
) {
    Dialog(
        onDismissRequest = { if (!update.isMandatory && !isDownloading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !update.isMandatory && !isDownloading,
            dismissOnClickOutside = !update.isMandatory && !isDownloading,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(24.dp)),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Icon Header Badge
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE8F1EE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Pembaruan Aplikasi",
                        tint = AppHeaderGreen,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Pembaruan Tersedia!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFE8F1EE)
                ) {
                    Text(
                        text = "Versi Baru: v${update.versionName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppHeaderGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Changelog Box
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "Catatan Pembaruan:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF333333)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF7F5F0)
                    ) {
                        Text(
                            text = update.changelog.ifBlank { "Peningkatan performa dan kestabilan aplikasi." },
                            fontSize = 13.sp,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(14.dp),
                            lineHeight = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isDownloading) {
                    val pct = ((downloadProgress ?: 0f) * 100f).toInt().coerceIn(0, 100)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (downloadProgress != null) {
                            LinearProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = AppHeaderGreen,
                                trackColor = Color(0xFFE2EBE7)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Mengunduh pembaruan… $pct%",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppHeaderGreen
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = AppHeaderGreen,
                                trackColor = Color(0xFFE2EBE7)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Menyiapkan pembaruan…",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppHeaderGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (!downloadError.isNullOrBlank()) {
                    Text(
                        text = downloadError,
                        color = Color(0xFFB91C1C),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                // Action Buttons
                Button(
                    onClick = onUpdate,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppHeaderGreen)
                ) {
                    Text(
                        text = when {
                            isDownloading -> "Mengunduh…"
                            !downloadError.isNullOrBlank() -> "Coba Lagi"
                            else -> "Update Sekarang"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (!update.isMandatory && !isDownloading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nanti Saja",
                            color = Color(0xFF7A8680),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
