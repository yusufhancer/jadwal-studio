package com.jadwalstudio.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jadwalstudio.app.utils.TaskProgressUtils

@Composable
fun ReminderPickerField(
    selectedOffsetsMinutes: List<Int>,
    onOffsetsChange: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Ingatkan Saya Sebelum Tenggat",
    enabled: Boolean = true
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    var customAmount by remember { mutableStateOf("2") }
    var customUnit by remember { mutableStateOf("Jam") } // "Hari", "Jam", "Menit"

    val allChips = remember(selectedOffsetsMinutes) {
        (TaskProgressUtils.PRESET_REMINDER_MINUTES + selectedOffsetsMinutes)
            .filter { it > 0 }
            .distinct()
            .sortedDescending()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = Color(0xFF4F7366),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF2D312E)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            allChips.forEach { mins ->
                val active = mins in selectedOffsetsMinutes
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) Color(0xFF4F7366) else Color(0xFFEFECE5),
                    border = if (active) null else BorderStroke(1.dp, Color(0xFFE0D9CC)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (enabled) Modifier.clickable {
                                val updated = if (active) {
                                    selectedOffsetsMinutes.filterNot { it == mins }
                                } else {
                                    (selectedOffsetsMinutes + mins).distinct().sortedDescending()
                                }
                                onOffsetsChange(updated)
                            } else Modifier
                        )
                ) {
                    Text(
                        text = TaskProgressUtils.formatReminderChipLabel(mins),
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color.White else Color(0xFF4C4637),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }

            if (enabled) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFF4F7366)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showCustomDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah pengingat kustom",
                            tint = Color(0xFF4F7366),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Kustom",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4F7366)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (selectedOffsetsMinutes.isEmpty()) {
                "Hanya diingatkan tepat saat tenggat."
            } else {
                "Aktif: ${selectedOffsetsMinutes.sortedDescending().joinToString(", ") { TaskProgressUtils.formatReminderChipLabel(it) }}"
            },
            fontSize = 11.sp,
            color = Color(0xFF6B706B)
        )
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Pengingat Kustom") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ingatkan saya berapa lama sebelum tenggat?", fontSize = 13.sp, color = Color(0xFF5C5648))
                    OutlinedTextField(
                        value = customAmount,
                        onValueChange = { txt -> if (txt.all { it.isDigit() } && txt.length <= 3) customAmount = txt },
                        label = { Text("Jumlah") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Hari", "Jam", "Menit").forEach { unit ->
                            val selected = customUnit == unit
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Color(0xFF4F7366) else Color(0xFFEFECE5),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { customUnit = unit }
                            ) {
                                Text(
                                    text = unit,
                                    color = if (selected) Color.White else Color(0xFF4C4637),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val qty = when (customUnit) {
                            "Hari" -> customAmount.toIntOrNull()?.coerceIn(1, 365) ?: 1
                            "Jam" -> customAmount.toIntOrNull()?.coerceIn(1, 720) ?: 1
                            else -> customAmount.toIntOrNull()?.coerceIn(1, 999) ?: 5
                        }
                        val mins = when (customUnit) {
                            "Hari" -> qty * 24 * 60
                            "Jam" -> qty * 60
                            else -> qty
                        }
                        onOffsetsChange((selectedOffsetsMinutes + mins).distinct().sortedDescending())
                        showCustomDialog = false
                    }
                ) {
                    Text("Tambahkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
