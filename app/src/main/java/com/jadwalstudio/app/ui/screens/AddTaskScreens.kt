package com.jadwalstudio.app.ui.screens

import com.jadwalstudio.app.ui.components.ReminderPickerField
import com.jadwalstudio.app.ui.theme.LoraFontFamily
import androidx.compose.runtime.saveable.rememberSaveable

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jadwalstudio.app.R

// ==========================================
// 1. SCREEN PILIH JENIS TUGAS (screen-tambah-tugas)
// ==========================================
@Composable
fun AddTaskChoiceScreen(
    onNavigateBack: () -> Unit = {},
    onChooseIndividual: () -> Unit = {},
    onChooseGroup: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3ED))
            .imePadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            // Header: Back Button + "Jenis Tugas"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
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
                    text = "Jenis Tugas",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtitle
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(
                    text = "Tambahkan Tugas",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pilih jenis tugas yang ingin Anda buat untuk mengatur jadwal dengan lebih baik.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF7A8680),
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Card 1: Tugas Individu
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ilustrasi_tugas_individu),
                        contentDescription = "Tugas Individu",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Tugas Individu",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF2E4841)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Buat tugas untuk diri sendiri. Atur tenggat waktu dan lacak progres belajar Anda secara mandiri.",
                        fontSize = 12.sp,
                        color = Color(0xFF666666),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onChooseIndividual,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                    ) {
                        Text(
                            text = "Pilih Tugas Individu",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Card 2: Tugas Kelompok
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ilustrasi_tugas_kelompok),
                        contentDescription = "Tugas Kelompok",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Tugas Kelompok",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LoraFontFamily,
                        color = Color(0xFF2E4841)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Buat tugas kelompok dan kolaborasi dengan teman sekelas. Bagikan tugas dan pantau progres bersama.",
                        fontSize = 12.sp,
                        color = Color(0xFF666666),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onChooseGroup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                    ) {
                        Text(
                            text = "Pilih Tugas Kelompok",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

// Daftar default mata pelajaran di aplikasi (mengikuti data mata pelajaran di Halaman Tugas)
val defaultSubjectsList = listOf(
    "Bahasa Indonesia",
    "Matematika",
    "Projek PPLG"
)

// Komponen Dropdown Pilihan Mata Pelajaran (Hanya memilih dari data yang ada di tugas)
@Composable
fun SubjectSelectField(
    selectedSubject: String,
    onSubjectSelected: (String) -> Unit,
    availableSubjects: List<String> = defaultSubjectsList,
    modifier: Modifier = Modifier,
    label: String = "Mata Pelajaran",
    placeholder: String = "Pilih Mata Pelajaran"
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color(0xFF2D312E)
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true },
            color = Color.White,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD6CEBF))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedSubject.ifBlank { placeholder },
                    fontSize = 15.sp,
                    color = if (selectedSubject.isNotBlank()) Color(0xFF1D1B20) else Color(0xFF79747E),
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Pilih",
                    tint = Color(0xFF4F7366),
                    modifier = Modifier.size(24.dp)
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(Color.White)
            ) {
                if (availableSubjects.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Belum ada mata pelajaran. Buat dulu di menu Tugas.",
                                color = Color(0xFF79747E),
                                fontSize = 13.sp
                            )
                        },
                        enabled = false,
                        onClick = {}
                    )
                } else {
                    availableSubjects.forEach { subject ->
                        val isChosen = subject.equals(selectedSubject, ignoreCase = true)
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = subject,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isChosen) Color(0xFF4F7366) else Color(0xFF2D312E),
                                        fontSize = 14.sp
                                    )
                                    if (isChosen) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Terpilih",
                                            tint = Color(0xFF4F7366),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSubjectSelected(subject)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachedFilePreviewCard(
    item: TaskAttachmentItem,
    onPreview: (() -> Unit)?,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, item.uri) {
        value = null
        value = withContext(Dispatchers.IO) {
            val uriStr = item.uri
            if (uriStr.isNullOrBlank()) null else runCatching {
                val uri = Uri.parse(uriStr)
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                if (options.outWidth <= 0 || options.outHeight <= 0) null else {
                    options.inJustDecodeBounds = false
                    options.inSampleSize = 1
                    while (options.outWidth / options.inSampleSize > 1024 || options.outHeight / options.inSampleSize > 1024) options.inSampleSize *= 2
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options)?.asImageBitmap() }
                }
            }.getOrNull()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFFC7DFD3), RoundedCornerShape(16.dp))
            .let { m -> if (onPreview != null) m.clickable { onPreview() } else m },
        color = Color(0xFFF1F8F4),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE2EDE7)),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = "Thumbnail",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = Color(0xFF4F7366),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E4841),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "✓ Berhasil dilampirkan",
                    fontSize = 11.5.sp,
                    color = Color(0xFF3F6B43),
                    fontWeight = FontWeight.Medium
                )
            }

            if (onPreview != null) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPreview() },
                    color = Color(0xFF4F7366),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Pratinjau",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Hapus",
                    tint = Color(0xFFB04A4A),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// Komponen Upload & Preview Lampiran File / Gambar (Mendukung Banyak File & Gambar)
@Composable
fun TaskAttachmentPicker(
    attachedImageUri: String? = null,
    attachedImageName: String? = null,
    onImageSelected: (uri: String?, name: String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    onChecking: (Boolean) -> Unit = {},
    onPreviewClick: (() -> Unit)? = null,
    attachments: List<TaskAttachmentItem> = emptyList(),
    onAddAttachments: ((List<TaskAttachmentItem>) -> Unit)? = null,
    onRemoveAttachment: ((TaskAttachmentItem) -> Unit)? = null,
    onPreviewItem: ((TaskAttachmentItem) -> Unit)? = null
) {
    val context = LocalContext.current
    var showOptionsDialog by remember { mutableStateOf(false) }

    val pickerScope = rememberCoroutineScope()
    var pickerError by remember { mutableStateOf<String?>(null) }
    var checkingFile by remember { mutableStateOf(false) }
    fun selectFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        checkingFile = true
        onChecking(true)
        pickerScope.launch {
            try {
                val added = mutableListOf<TaskAttachmentItem>()
                val errors = mutableListOf<String>()
                for (uri in uris) {
                    try {
                        val name = com.jadwalstudio.app.data.validateAttachmentInput(context, uri)
                        val sizeBytes = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use {
                            it.length.takeIf { len -> len > 0L } ?: 0L
                        } ?: 0L
                        added += TaskAttachmentItem(
                            id = java.util.UUID.randomUUID().toString(),
                            uri = uri.toString(),
                            name = name,
                            sizeBytes = sizeBytes
                        )
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        errors += e.message ?: "Lampiran tidak dapat dibaca."
                    }
                }
                if (added.isNotEmpty()) {
                    if (onAddAttachments != null) {
                        onAddAttachments(added)
                    } else {
                        val first = added.first()
                        onImageSelected(first.uri, first.name)
                    }
                }
                pickerError = errors.firstOrNull()
            } finally { checkingFile = false; onChecking(false) }
        }
    }
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selectFiles(it) }
    val filePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selectFiles(it) }

    val displayedItems = remember(attachments, attachedImageUri, attachedImageName) {
        if (onAddAttachments != null) attachments
        else if (!attachedImageUri.isNullOrBlank()) listOf(
            TaskAttachmentItem(
                id = attachedImageUri,
                uri = attachedImageUri,
                name = attachedImageName ?: "lampiran_tugas"
            )
        )
        else emptyList()
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (checkingFile) Text("Memeriksa lampiran…", color = Color(0xFF4F7366))
        if (pickerError != null) Text(pickerError!!, color = Color(0xFFD9534F))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Lampirkan Dokumentasi Tugas",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF363B37)
            )
            if (displayedItems.isNotEmpty()) {
                Text(
                    text = "${displayedItems.size} File",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4F7366)
                )
            }
        }

        displayedItems.forEach { item ->
            AttachedFilePreviewCard(
                item = item,
                onPreview = when {
                    onPreviewItem != null -> ({ onPreviewItem(item) })
                    onPreviewClick != null -> onPreviewClick
                    else -> null
                },
                onRemove = {
                    if (onRemoveAttachment != null) onRemoveAttachment(item)
                    else onImageSelected(null, null)
                }
            )
        }

        if (displayedItems.isEmpty() || onAddAttachments != null) {
            // Upload Dropzone (FigCraft 294-301 / 870-878)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (displayedItems.isEmpty()) 82.dp else 68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showOptionsDialog = true },
                color = Color(0xFFFFFBFB),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFD6CEBF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ilustrasi_unggah_file),
                        contentDescription = "Unggah File",
                        modifier = Modifier.size(if (displayedItems.isEmpty()) 52.dp else 40.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (displayedItems.isEmpty()) "Klik untuk unggah file" else "+ Tambah gambar / dokumen lain",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF212621)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Bisa pilih beberapa gambar di galeri / file sekaligus",
                            fontSize = 11.5.sp,
                            color = Color(0xFF63685E)
                        )
                    }
                }
            }
            Text(
                text = "Format yang didukung: PDF, JPG, PNG, DOCX (Maks. 10 MB/file)",
                fontSize = 11.sp,
                color = Color(0xFF6B7671)
            )
        }
    }

    if (showOptionsDialog) {
        Dialog(
            onDismissRequest = { showOptionsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .clip(RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E0D3))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lampirkan Dokumentasi",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            fontFamily = LoraFontFamily,
                            color = Color(0xFF2E4841)
                        )
                        IconButton(onClick = { showOptionsDialog = false }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = Color(0xFF5C5648),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = "Pilih sumber lampiran untuk diunggah (PDF, JPG, PNG, DOCX • Maks. 10 MB):",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = Color(0xFF5C5648)
                    )

                    // Pilihan 1: Pilih Gambar di Galeri
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                showOptionsDialog = false
                                imagePickerLauncher.launch(arrayOf("image/jpeg", "image/png"))
                            },
                        color = Color(0xFFF5F3ED),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFE4E0D3))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFE7EEEA)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Collections,
                                        contentDescription = null,
                                        tint = Color(0xFF2E4841),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pilih Gambar di Galeri",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF212621)
                                )
                                Text(
                                    text = "Format foto tugas (JPG, PNG, JPEG)",
                                    fontSize = 11.sp,
                                    color = Color(0xFF63685E)
                                )
                            }
                        }
                    }

                    // Pilihan 2: Pilih File / Dokumen
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                showOptionsDialog = false
                                filePickerLauncher.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                            },
                        color = Color(0xFFE7EEEA),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFD2E2D9))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        tint = Color(0xFF4F7366),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pilih File / Dokumen",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E4841)
                                )
                                Text(
                                    text = "Dokumen file (PDF, DOCX, gambar)",
                                    fontSize = 11.sp,
                                    color = Color(0xFF4F7366)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Button(
                        onClick = { showOptionsDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF0ECE4))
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
}

// Komponen Input Deadline Cerdas dengan Pemilih Kalender dan Pilihan Cepat
@Composable
fun TaskDeadlinePickerField(
    deadline: String,
    onDeadlineChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val quickOptions = listOf("Hari Ini", "Besok", "Lusa", "3 Hari", "1 Minggu")
    val dateIso = com.jadwalstudio.app.utils.TaskDateUtils.extractDatePart(deadline)
    val timePart = com.jadwalstudio.app.utils.TaskDateUtils.extractTimePart(deadline).ifBlank { "23:59" }
    val dateDisplay = if (dateIso.isNotBlank()) {
        com.jadwalstudio.app.utils.TaskDateUtils.formatDateForPickerButton(dateIso)
    } else {
        "Pilih Tanggal"
    }

    Column(modifier = modifier) {
        Text(
            text = "Deadline Pengumpulan (Tanggal & Jam)",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color(0xFF2D312E)
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Pilih Tanggal
            Surface(
                modifier = Modifier
                    .weight(1.35f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFFD6CEBF), RoundedCornerShape(12.dp))
                    .clickable {
                        val cal = java.util.Calendar.getInstance()
                        if (dateIso.isNotBlank()) {
                            val parts = dateIso.split("-")
                            if (parts.size == 3) {
                                cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
                            }
                        }
                        android.app.DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                val selectedCal = java.util.Calendar.getInstance().apply {
                                    set(year, month, dayOfMonth)
                                }
                                val isoFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
                                val pickedIso = isoFmt.format(selectedCal.time)
                                onDeadlineChange(
                                    com.jadwalstudio.app.utils.TaskDateUtils.combineDateAndTime(pickedIso, timePart)
                                )
                            },
                            cal.get(java.util.Calendar.YEAR),
                            cal.get(java.util.Calendar.MONTH),
                            cal.get(java.util.Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                shape = RoundedCornerShape(12.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dateDisplay,
                        fontSize = 13.5.sp,
                        fontWeight = if (dateIso.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (dateIso.isNotBlank()) Color(0xFF2D312E) else Color(0xFF888888),
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = "Pilih Tanggal Deadline",
                        tint = Color(0xFF4F7366),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Pilih Jam
            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFFD6CEBF), RoundedCornerShape(12.dp))
                    .clickable {
                        val (initHour, initMinute) = timePart.split(":")
                            .let { (it.getOrNull(0)?.toIntOrNull() ?: 23) to (it.getOrNull(1)?.toIntOrNull() ?: 59) }
                        android.app.TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                val formattedTime = String.format(java.util.Locale.ROOT, "%02d:%02d", hourOfDay, minute)
                                val baseDate = dateIso.ifBlank {
                                    com.jadwalstudio.app.utils.TaskDateUtils.normalizeDeadline("Hari Ini")
                                }
                                onDeadlineChange(
                                    com.jadwalstudio.app.utils.TaskDateUtils.combineDateAndTime(baseDate, formattedTime)
                                )
                            },
                            initHour,
                            initMinute,
                            true
                        ).show()
                    },
                shape = RoundedCornerShape(12.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = timePart,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2D312E),
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = "Pilih Jam Deadline",
                        tint = Color(0xFF4F7366),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Choice Chips (mempertahankan jam yang dipilih)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickOptions.forEach { opt ->
                val chipDateIso = com.jadwalstudio.app.utils.TaskDateUtils.normalizeDeadline(opt)
                val isSelected = dateIso == chipDateIso
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) Color(0xFF4F7366) else Color(0xFFEFECE5),
                    modifier = Modifier.clickable {
                        onDeadlineChange(
                            com.jadwalstudio.app.utils.TaskDateUtils.combineDateAndTime(opt, timePart)
                        )
                    }
                ) {
                    Text(
                        text = opt,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else Color(0xFF4C4637),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// 2. SCREEN ISI TUGAS INDIVIDU (screen-tambah-tugas-individu)
// ==========================================
@Composable
fun AddIndividualTaskScreen(
    onNavigateBack: () -> Unit = {},
    availableSubjects: List<String> = defaultSubjectsList,
    onSaveSuccess: (title: String, subject: String, deadline: String, isUrgent: Boolean, imageUri: String?, imageName: String?, description: String, notes: String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSaveWithAttachments: ((title: String, subject: String, deadline: String, isUrgent: Boolean, attachments: List<TaskAttachmentItem>, description: String, notes: String) -> Unit)? = null,
    onSaveWithOptions: ((title: String, subject: String, deadline: String, isUrgent: Boolean, attachments: List<TaskAttachmentItem>, description: String, notes: String, reminderOffsets: List<Int>) -> Unit)? = null
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf(availableSubjects.firstOrNull() ?: "") }
    var deadline by rememberSaveable {
        mutableStateOf(com.jadwalstudio.app.utils.TaskDateUtils.combineDateAndTime("Besok", "23:59"))
    }
    var reminderOffsets by rememberSaveable { mutableStateOf(listOf(4320, 1440, 60)) }
    var isUrgent by rememberSaveable { mutableStateOf(false) }
    var difficulty by rememberSaveable { mutableStateOf("Sedang") }
    var showInCalendar by rememberSaveable { mutableStateOf(false) }
    var attachedFiles by remember { mutableStateOf<List<TaskAttachmentItem>>(emptyList()) }
    var previewAttachmentId by remember { mutableStateOf<String?>(null) }
    var checkingAttachment by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3ED))
            .imePadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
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
                    text = "Tambah Tugas",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Judul Tugas
                Column {
                    Text(text = "Judul Tugas", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2D312E))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text("Masukkan Judul Tugas") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Color.White,
                            focusedContainerColor = Color.White
                        ),
                        singleLine = true
                    )
                }

                // Mata Pelajaran (Memilih dari data mata pelajaran)
                SubjectSelectField(
                    selectedSubject = subject,
                    onSubjectSelected = { subject = it },
                    availableSubjects = availableSubjects
                )

                // Deadline Pengumpulan dengan Kalender, Jam & Quick Chips
                TaskDeadlinePickerField(
                    deadline = deadline,
                    onDeadlineChange = { deadline = it }
                )

                ReminderPickerField(
                    selectedOffsetsMinutes = reminderOffsets,
                    onOffsetsChange = { reminderOffsets = it },
                    title = "Ingatkan Saya Dalam..."
                )

                // Tingkat Prioritas (Prioritas vs Biasa)
                Column {
                    Text(text = "Tingkat Prioritas", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2D312E))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isUrgent = true },
                            color = if (isUrgent) Color(0xFF2D463E) else Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isUrgent) Color(0xFF2D463E) else Color(0xFFE5E0D3))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Prioritas",
                                    color = if (isUrgent) Color.White else Color(0xFF333333),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isUrgent = false },
                            color = if (!isUrgent) Color(0xFF2D463E) else Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (!isUrgent) Color(0xFF2D463E) else Color(0xFFE5E0D3))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Biasa",
                                    color = if (!isUrgent) Color.White else Color(0xFF333333),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                }

                // Tingkat Kesulitan (Opsional: Mudah, Sedang, Sulit - PRD 1.5 Bagian 6)
                Column {
                    Text(text = "Tingkat Kesulitan (Opsional)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2D312E))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("Mudah", "Sedang", "Sulit").forEach { level ->
                            val isSelected = difficulty == level
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { difficulty = level },
                                color = if (isSelected) Color(0xFF2D463E) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) Color(0xFF2D463E) else Color(0xFFE5E0D3))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = level,
                                        color = if (isSelected) Color.White else Color(0xFF333333),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Tampilkan di Kalender (PRD 1.5 Bagian 6)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tampilkan di Kalender",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2D312E)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tampilkan pada tanggal deadline di kalender",
                                fontSize = 11.5.sp,
                                color = Color(0xFF7A8680)
                            )
                        }
                        Switch(
                            checked = showInCalendar,
                            onCheckedChange = { showInCalendar = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF4F7366),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFDCE0D4)
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi tugas") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFD6CEBF),
                        focusedBorderColor = Color(0xFF4F7366)
                    )
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan pengerjaan") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFD6CEBF),
                        focusedBorderColor = Color(0xFF4F7366)
                    )
                )
                // Upload Lampiran File / Foto Soal (Multi)
                TaskAttachmentPicker(
                    attachments = attachedFiles,
                    onChecking = { checkingAttachment = it },
                    onAddAttachments = { added ->
                        val existingUris = attachedFiles.mapNotNull { it.uri }.toSet()
                        attachedFiles = attachedFiles + added.filter { it.uri !in existingUris }
                    },
                    onRemoveAttachment = { item ->
                        attachedFiles = attachedFiles.filterNot { it.id == item.id && it.uri == item.uri }
                    },
                    onPreviewItem = { item ->
                        previewAttachmentId = item.id
                    }
                )
                if (previewAttachmentId != null && attachedFiles.isNotEmpty()) {
                    TaskImagePreviewDialog(
                        task = SubjectTaskItem(
                            title = title.ifBlank { "Tugas Baru" },
                            isUrgent = isUrgent,
                            isGroup = false,
                            due = deadline,
                            subject = subject.ifBlank { "Mata Pelajaran" },
                            attachedImageUri = attachedFiles.firstOrNull()?.uri,
                            attachedImageName = attachedFiles.firstOrNull()?.name,
                            attachments = attachedFiles,
                            description = description,
                            notes = notes
                        ),
                        initialAttachmentId = previewAttachmentId,
                        onDismiss = { previewAttachmentId = null }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Button: Simpan Tugas
                Button(
                    onClick = {
                        when {
                            onSaveWithOptions != null -> onSaveWithOptions(title, subject, deadline, isUrgent, attachedFiles, description, notes, reminderOffsets)
                            onSaveWithAttachments != null -> onSaveWithAttachments(title, subject, deadline, isUrgent, attachedFiles, description, notes)
                            else -> onSaveSuccess(title, subject, deadline, isUrgent, attachedFiles.firstOrNull()?.uri, attachedFiles.firstOrNull()?.name, description, notes)
                        }
                    },
                    enabled = !checkingAttachment,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                ) {
                    Text(
                        text = "Simpan Tugas",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ==========================================
// 3. SCREEN ISI TUGAS KELOMPOK (screen-tambah-tugas-kelompok)
// ==========================================
@Composable
fun AddGroupTaskScreen(
    onNavigateBack: () -> Unit = {},
    availableSubjects: List<String> = defaultSubjectsList,
    groupMembers: List<Pair<String, String>> = emptyList(),
    onNavigateToNext: (title: String, subject: String, deadline: String, isUrgent: Boolean, imageUri: String?, imageName: String?, description: String, notes: String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onNavigateToNextWithAttachments: ((title: String, subject: String, deadline: String, isUrgent: Boolean, attachments: List<TaskAttachmentItem>, description: String, notes: String) -> Unit)? = null,
    onNavigateToNextWithOptions: ((title: String, subject: String, deadline: String, isUrgent: Boolean, attachments: List<TaskAttachmentItem>, description: String, notes: String, reminderOffsets: List<Int>) -> Unit)? = null,
    onNavigateToNextWithAssignees: ((title: String, subject: String, deadline: String, isUrgent: Boolean, attachments: List<TaskAttachmentItem>, description: String, notes: String, reminderOffsets: List<Int>, assigneeIds: List<String>) -> Unit)? = null
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf(availableSubjects.firstOrNull() ?: "Projek PPLG") }
    var deadline by rememberSaveable {
        mutableStateOf(com.jadwalstudio.app.utils.TaskDateUtils.combineDateAndTime("3 hari", "23:59"))
    }
    var reminderOffsets by rememberSaveable { mutableStateOf(listOf(4320, 1440, 60)) }
    var selectedAssigneeIds by rememberSaveable {
        mutableStateOf(if (groupMembers.size == 1) listOf(groupMembers.first().first) else emptyList())
    }
    var isUrgent by rememberSaveable { mutableStateOf(false) }
    var difficulty by rememberSaveable { mutableStateOf("Sedang") }
    var showInCalendar by rememberSaveable { mutableStateOf(false) }
    var attachedFiles by remember { mutableStateOf<List<TaskAttachmentItem>>(emptyList()) }
    var previewGroupAttachmentId by remember { mutableStateOf<String?>(null) }
    var checkingAttachment by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3ED))
            .imePadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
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
                    text = "Tambah Tugas",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Judul Tugas
                Column {
                    Text(text = "Judul Tugas", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2D312E))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text("Masukkan Judul Tugas Kelompok") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Color.White,
                            focusedContainerColor = Color.White
                        ),
                        singleLine = true
                    )
                }

                // Mata Pelajaran (Memilih dari data mata pelajaran)
                SubjectSelectField(
                    selectedSubject = subject,
                    onSubjectSelected = { subject = it },
                    availableSubjects = availableSubjects
                )

                // Deadline Pengumpulan dengan Kalender, Jam & Quick Chips
                TaskDeadlinePickerField(
                    deadline = deadline,
                    onDeadlineChange = { deadline = it }
                )

                ReminderPickerField(
                    selectedOffsetsMinutes = reminderOffsets,
                    onOffsetsChange = { reminderOffsets = it },
                    title = "Ingatkan Saya Dalam..."
                )

                // Tingkat Prioritas
                Column {
                    Text(text = "Tingkat Prioritas", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2D312E))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isUrgent = true },
                            color = if (isUrgent) Color(0xFF2D463E) else Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isUrgent) Color(0xFF2D463E) else Color(0xFFE5E0D3))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Prioritas",
                                    color = if (isUrgent) Color.White else Color(0xFF333333),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isUrgent = false },
                            color = if (!isUrgent) Color(0xFF2D463E) else Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (!isUrgent) Color(0xFF2D463E) else Color(0xFFE5E0D3))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Biasa",
                                    color = if (!isUrgent) Color.White else Color(0xFF333333),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                }

                // Tingkat Kesulitan (Opsional: Mudah, Sedang, Sulit - PRD 1.5 Bagian 7)
                Column {
                    Text(text = "Tingkat Kesulitan (Opsional)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2D312E))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("Mudah", "Sedang", "Sulit").forEach { level ->
                            val isSelected = difficulty == level
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { difficulty = level },
                                color = if (isSelected) Color(0xFF2D463E) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) Color(0xFF2D463E) else Color(0xFFE5E0D3)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = level,
                                        color = if (isSelected) Color.White else Color(0xFF333333),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Tampilkan di Kalender (PRD 1.5 Bagian 7)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E0D3))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tampilkan di Kalender",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2D312E)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tampilkan pada tanggal deadline di kalender anggota",
                                fontSize = 11.5.sp,
                                color = Color(0xFF7A8680)
                            )
                        }
                        Switch(
                            checked = showInCalendar,
                            onCheckedChange = { showInCalendar = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF4F7366),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFDCE0D4)
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi tugas") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFD6CEBF),
                        focusedBorderColor = Color(0xFF4F7366)
                    )
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan pengerjaan") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFD6CEBF),
                        focusedBorderColor = Color(0xFF4F7366)
                    )
                )
                // Upload Area (Multi)
                TaskAttachmentPicker(
                    attachments = attachedFiles,
                    onChecking = { checkingAttachment = it },
                    onAddAttachments = { added ->
                        val existingUris = attachedFiles.mapNotNull { it.uri }.toSet()
                        attachedFiles = attachedFiles + added.filter { it.uri !in existingUris }
                    },
                    onRemoveAttachment = { item ->
                        attachedFiles = attachedFiles.filterNot { it.id == item.id && it.uri == item.uri }
                    },
                    onPreviewItem = { item ->
                        previewGroupAttachmentId = item.id
                    }
                )
                if (previewGroupAttachmentId != null && attachedFiles.isNotEmpty()) {
                    TaskImagePreviewDialog(
                        task = SubjectTaskItem(
                            title = title.ifBlank { "Tugas Kelompok Baru" },
                            isUrgent = isUrgent,
                            isGroup = true,
                            due = deadline,
                            subject = subject.ifBlank { "Mata Pelajaran" },
                            attachedImageUri = attachedFiles.firstOrNull()?.uri,
                            attachedImageName = attachedFiles.firstOrNull()?.name,
                            attachments = attachedFiles,
                            description = description,
                            notes = notes
                        ),
                        initialAttachmentId = previewGroupAttachmentId,
                        onDismiss = { previewGroupAttachmentId = null }
                    )
                }

                // Wajib pilih minimal 1 anggota yang ditugaskan
                if (groupMembers.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(
                            1.dp,
                            if (selectedAssigneeIds.isEmpty()) Color(0xFFD9534F) else Color(0xFFE5E0D3)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Ditugaskan Kepada (Wajib pilih minimal 1)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2D312E)
                            )
                            Text(
                                text = "Hanya anggota yang dipilih yang bisa mengubah progres bar & mengunggah dokumentasi.",
                                fontSize = 11.sp,
                                color = Color(0xFF7A8680)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            groupMembers.forEach { (mid, mName) ->
                                val checked = mid in selectedAssigneeIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            selectedAssigneeIds = if (checked) {
                                                selectedAssigneeIds - mid
                                            } else {
                                                selectedAssigneeIds + mid
                                            }
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedAssigneeIds = if (isChecked) {
                                                selectedAssigneeIds + mid
                                            } else {
                                                selectedAssigneeIds - mid
                                            }
                                        }
                                    )
                                    Text(
                                        text = mName,
                                        fontSize = 13.sp,
                                        color = Color(0xFF2D312E),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (selectedAssigneeIds.isEmpty()) {
                                Text(
                                    text = "Pilih minimal 1 anggota sebelum menyimpan tugas.",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFD9534F)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Button: Selanjutnya (mengarah ke Buat Kelompok)
                val assigneesReady = groupMembers.isEmpty() || selectedAssigneeIds.isNotEmpty()
                Button(
                    onClick = {
                        when {
                            onNavigateToNextWithAssignees != null -> onNavigateToNextWithAssignees(
                                title, subject, deadline, isUrgent, attachedFiles, description, notes, reminderOffsets, selectedAssigneeIds
                            )
                            onNavigateToNextWithOptions != null -> onNavigateToNextWithOptions(title, subject, deadline, isUrgent, attachedFiles, description, notes, reminderOffsets)
                            onNavigateToNextWithAttachments != null -> onNavigateToNextWithAttachments(title, subject, deadline, isUrgent, attachedFiles, description, notes)
                            else -> onNavigateToNext(title, subject, deadline, isUrgent, attachedFiles.firstOrNull()?.uri, attachedFiles.firstOrNull()?.name, description, notes)
                        }
                    },
                    enabled = !checkingAttachment && assigneesReady,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                ) {
                    Text(
                        text = "Simpan Tugas Kelompok",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ==========================================
// 4. SCREEN BUAT KELOMPOK (screen-buat-kelompok)
// ==========================================
@Composable
fun CreateGroupScreen(
    onNavigateBack: () -> Unit = {},
    availableSubjects: List<String> = emptyList(),
    onCreateGroupSuccess: (String, String) -> Unit = { _, _ -> }
) {
    var groupName by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var subjectError by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F3ED))
            .imePadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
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
                    text = "Buat Kelompok",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    color = Color(0xFF2E4841),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ilustrasi_buat_kelompok),
                    contentDescription = "Ilustrasi Buat Kelompok",
                    modifier = Modifier.size(240.dp, 200.dp)
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Nama Kelompok (FigCraft 882-884)
                Column {
                    Text(text = "Nama Kelompok", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF212621))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it; errorMessage = "" },
                        placeholder = { Text("Contoh: Project Website Sekolah", color = Color(0xFF63685E)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Color.White,
                            focusedContainerColor = Color.White
                        ),
                        singleLine = true
                    )
                    if (errorMessage.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = errorMessage,
                            color = Color(0xFFD9534F),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Mata Pelajaran Kelompok * (Pilih dari daftar mata pelajaran seperti form tugas)
                Column {
                    SubjectSelectField(
                        selectedSubject = description,
                        onSubjectSelected = {
                            description = it
                            subjectError = ""
                        },
                        availableSubjects = availableSubjects,
                        label = "Mata Pelajaran Kelompok *",
                        placeholder = "Pilih mata pelajaran",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (availableSubjects.isEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Belum ada mata pelajaran. Tambahkan mata pelajaran di menu Tugas terlebih dahulu.",
                            color = Color(0xFF63685E),
                            fontSize = 12.sp
                        )
                    }
                    if (subjectError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subjectError,
                            color = Color(0xFFD9534F),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Info Card (FigCraft 888-889, 892-893)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFD6CEBE))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = Color(0xFFE3CE0F),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Setelah kelompok dibuat, kamu akan menjadi Owner dan bisa mengundang teman melalui link.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = Color(0xFF63685E)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Button: Buat Kelompok
                Button(
                    onClick = {
                        when {
                            groupName.isBlank() -> errorMessage = "Nama kelompok wajib diisi."
                            description.isBlank() -> subjectError = "Mata pelajaran kelompok wajib diisi."
                            else -> onCreateGroupSuccess(groupName.trim(), description.trim())
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F7366))
                ) {
                    Text(
                        text = "Buat Kelompok",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
