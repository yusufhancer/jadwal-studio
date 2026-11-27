package com.jadwalstudio.app

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import com.jadwalstudio.app.data.*
import com.jadwalstudio.app.notifications.ReminderPlanner
import com.jadwalstudio.app.notifications.ReminderScheduler
import com.jadwalstudio.app.ui.screens.*
import com.jadwalstudio.app.ui.components.AppBottomNavigationBar
import com.jadwalstudio.app.ui.components.AppUpdateDialog
import com.jadwalstudio.app.ui.components.BottomNavTab
import com.jadwalstudio.app.ui.components.HeaderUser
import com.jadwalstudio.app.ui.components.LocalHeaderUser
import com.jadwalstudio.app.ui.theme.JadwalStudioTheme
import com.jadwalstudio.app.utils.TaskDateUtils
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class Screen { SPLASH, ONBOARDING, LOGIN, REGISTER, FORGOT_PASSWORD, OTP_RECOVERY, RESET_PASSWORD, HOME, TASKS, TASK_DETAIL, TASK_EDIT,
    ADD_TASK_CHOICE, ADD_TASK_INDIVIDUAL, ADD_TASK_GROUP, CREATE_GROUP, GROUPS, GROUP_DETAIL,
    GROUP_MEMBERS, GROUP_INVITE, GROUP_LOGS, ALL_GROUP_TASKS, SCHEDULE, ADD_SCHEDULE, ADD_EVENT, TRANSFER_OWNERSHIP }

class StudioModel(application: Application) : AndroidViewModel(application) {
    val repository = StudioRepository(application)
    var pendingInvite by mutableStateOf("")
    var pendingRecoveryToken by mutableStateOf("")
    var pendingNotificationTaskId by mutableStateOf("")
    var pendingNotificationSchedule by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {
    private lateinit var model: StudioModel
    private fun extractFragmentOrQuery(uri: android.net.Uri, key: String): String {
        uri.getQueryParameter(key)?.takeIf { it.isNotBlank() }?.let { return it }
        val frag = uri.fragment.orEmpty()
        val found = Regex("(?:^|&)$key=([^&]+)").find(frag)?.groupValues?.getOrNull(1) ?: return ""
        return runCatching { java.net.URLDecoder.decode(found, "UTF-8") }.getOrDefault(found)
    }
    private fun acceptInvite(intent: Intent?) {
        val taskExtra = intent?.getStringExtra(ReminderScheduler.EXTRA_TASK_ID).orEmpty()
        if (taskExtra.isNotBlank()) {
            model.pendingNotificationTaskId = taskExtra
        }
        if (intent?.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_SCHEDULE, false) == true) {
            model.pendingNotificationSchedule = true
        }
        val uri = intent?.data ?: return
        if (uri.scheme == "jadwalstudio" && uri.host == "join") {
            val token = uri.lastPathSegment.orEmpty()
            if (token.matches(Regex("^[A-Za-z0-9_-]{4,100}$"))) model.pendingInvite = token
        } else if (uri.scheme == "jadwalstudio" && uri.host == "reset-password") {
            val token = extractFragmentOrQuery(uri, "access_token")
            if (token.isNotBlank()) model.pendingRecoveryToken = token
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptInvite(intent)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = ViewModelProvider(this)[StudioModel::class.java]
        acceptInvite(intent)
        setContent {
            JadwalStudioTheme {
                AppNavigation(
                    repository = model.repository,
                    pendingInvite = model.pendingInvite,
                    pendingRecoveryToken = model.pendingRecoveryToken,
                    onRecoveryConsumed = { model.pendingRecoveryToken = "" },
                    pendingNotificationTaskId = model.pendingNotificationTaskId,
                    pendingNotificationSchedule = model.pendingNotificationSchedule,
                    onNotificationRouteConsumed = {
                        model.pendingNotificationTaskId = ""
                        model.pendingNotificationSchedule = false
                    }
                ) { model.pendingInvite = "" }
            }
        }
    }
}

@Composable
fun AppNavigation(
    repository: StudioRepository,
    pendingInvite: String = "",
    pendingRecoveryToken: String = "",
    onRecoveryConsumed: () -> Unit = {},
    pendingNotificationTaskId: String = "",
    pendingNotificationSchedule: Boolean = false,
    onNotificationRouteConsumed: () -> Unit = {},
    onInviteConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screen by rememberSaveable { mutableStateOf(Screen.SPLASH) }
    var navigatingBack by remember { mutableStateOf(false) }
    var subjectName by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf("Senin") }
    var groupId by rememberSaveable { mutableStateOf("") }
    var taskId by rememberSaveable { mutableStateOf("") }
    var editScheduleId by rememberSaveable { mutableStateOf("") }
    var returnFromTask by rememberSaveable { mutableStateOf(Screen.TASK_DETAIL) }
    var returnFromGroup by rememberSaveable { mutableStateOf(Screen.TASKS) }
    var returnFromGroups by rememberSaveable { mutableStateOf(Screen.TASKS) }
    var returnFromAddTask by rememberSaveable { mutableStateOf(Screen.TASKS) }
    var inviteLink by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var lastUpdateCheckMs by rememberSaveable { mutableStateOf(0L) }
    var lastNotifiedVersionCode by rememberSaveable { mutableStateOf(0) }
    var dismissedVersionCode by rememberSaveable { mutableStateOf(0) }
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    var pendingTestNotification by remember { mutableStateOf(false) }
    var reminderPrefs by remember { mutableStateOf(ReminderScheduler.loadPreferences(context)) }
    var reminderClockTick by remember { mutableStateOf(0) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateDownloadProgress by remember { mutableStateOf<Float?>(null) }
    var updateDownloadError by remember { mutableStateOf<String?>(null) }
    var pendingInstallApkPath by rememberSaveable { mutableStateOf("") }
    var selectedCalendarDate by rememberSaveable { mutableStateOf("") }
    var recoveryEmail by rememberSaveable { mutableStateOf("") }
    var recoveryAccessToken by rememberSaveable { mutableStateOf("") }
    val calendarEvents = remember {
        mutableStateListOf<CalendarEventItem>().apply {
            val raw = repository.loadCalendarEventsJson()
            if (raw.isNotBlank()) {
                runCatching {
                    val arr = org.json.JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            CalendarEventItem(
                                id = o.optString("id"),
                                title = o.optString("title"),
                                scope = o.optString("scope", "personal"),
                                groupId = o.optString("groupId").takeIf { it.isNotBlank() },
                                groupName = o.optString("groupName"),
                                eventDate = o.optString("eventDate"),
                                startTime = o.optString("startTime", "09:00"),
                                endTime = o.optString("endTime").takeIf { it.isNotBlank() },
                                marker = o.optString("marker", "#498EE2"),
                                notes = o.optString("notes")
                            )
                        )
                    }
                }
            }
        }
    }
    fun saveCalendarEvents() {
        val arr = org.json.JSONArray()
        calendarEvents.forEach { e ->
            arr.put(
                json(
                    "id" to e.id,
                    "title" to e.title,
                    "scope" to e.scope,
                    "groupId" to (e.groupId ?: ""),
                    "groupName" to e.groupName,
                    "eventDate" to e.eventDate,
                    "startTime" to e.startTime,
                    "endTime" to (e.endTime ?: ""),
                    "marker" to e.marker,
                    "notes" to e.notes
                )
            )
        }
        repository.saveCalendarEventsJson(arr.toString())
    }

    fun work(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { action() }
            catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (error is ApiException && error.code == 401 && screen != Screen.LOGIN) {
                    repository.clearSession()
                    message = "Sesi tidak valid. Silakan masuk kembali."
                    screen = Screen.LOGIN
                } else message = error.message ?: "Operasi gagal. Coba lagi."
            } finally { busy = false }
        }
    }
    suspend fun refreshAfterSave() {
        try { repository.refresh() }
        catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            if (error is ApiException && error.code == 401) throw error
            message = "Perubahan tersimpan, tetapi daftar belum diperbarui. Buka profil lewat foto/inisial di header, lalu pilih Muat Ulang."
        }
    }
    fun mutate(method: String, path: String, body: JSONObject? = null, after: (JSONObject) -> Unit = {}) {
        work {
            val result = repository.request(method, path, body)
            refreshAfterSave()
            after(result)
        }
    }

    val state = repository.state
    val user = remember(state) { state.optJSONObject("user") ?: JSONObject() }
    val uid = remember(user) { user.optString("id") }
    val groups = remember(state) { state.items("groups") }
    val groupPairs = remember(groups) { groups.map { it.optString("id") to it.optString("name") } }
    val group = remember(groups, groupId) { groups.firstOrNull { it.optString("id") == groupId } }
    val rawTasks = remember(state) { state.items("tasks") }
    val tasks = remember(rawTasks, groups) {
        val groupNameById = groups.associate { it.optString("id") to it.optString("name") }
        rawTasks.map { row ->
            val id = row.optString("id")
            val gid = row.optString("group_id").takeUnless { it.isEmpty() || it == "null" }
            val serverAtts = row.items("attachments")
            val localAtts = repository.localAttachments(id)
            val attItems = if (serverAtts.isNotEmpty()) {
                serverAtts.map { srv ->
                    val sId = srv.optString("id")
                    val sName = srv.optString("name", "Lampiran Tugas")
                    val matchedLocal = localAtts.firstOrNull {
                        (sId.isNotBlank() && it.optString("id") == sId) || it.optString("name") == sName
                    }
                    TaskAttachmentItem(
                        id = sId.ifBlank { matchedLocal?.optString("id").orEmpty() },
                        uri = matchedLocal?.optString("fileUri")?.takeIf { it.isNotBlank() },
                        name = sName.ifBlank { matchedLocal?.optString("name") ?: "Lampiran Tugas" },
                        sizeBytes = srv.optLong("size", 0L).takeIf { it > 0L } ?: matchedLocal?.optLong("size", 0L) ?: 0L
                    )
                }
            } else {
                localAtts.map { loc ->
                    TaskAttachmentItem(
                        id = loc.optString("id"),
                        uri = loc.optString("fileUri").takeIf { it.isNotBlank() },
                        name = loc.optString("name", "Lampiran Tugas"),
                        sizeBytes = loc.optLong("size", 0L)
                    )
                }
            }
            val firstAtt = attItems.firstOrNull()
            SubjectTaskItem(id = id, title = row.optString("title"), isUrgent = row.optInt("priority") == 1,
                isGroup = gid != null, due = row.optString("deadline"), completed = row.optString("status") == "Done",
                subject = row.optString("subject"), status = row.optString("status"), groupId = gid,
                attachedImageUri = firstAtt?.uri,
                attachedImageName = firstAtt?.name,
                attachedSizeBytes = firstAtt?.sizeBytes ?: 0L,
                attachments = attItems,
                groupName = gid?.let { groupNameById[it] } ?: "",
                description = row.optString("description"), notes = row.optString("notes"))
        }
    }
    val individualTasks = remember(tasks) { tasks.filter { !it.isGroup } }
    val deadlineAgendas = remember(tasks) {
        tasks.filter { it.due.isNotBlank() }.map { t ->
            CalendarAgendaItem.TaskDeadline(
                taskId = t.id,
                taskTitle = t.title,
                subjectOrGroup = if (t.isGroup) t.groupName else t.subject,
                deadlineTime = t.due
            )
        }
    }
    val subjects = remember(state) { state.items("subjects") }
    val subjectNames = remember(subjects) { mutableStateListOf<String>().apply { addAll(subjects.map { it.optString("name") }) } }
    val schedules = remember(state) {
        state.items("schedules").map { row -> ScheduleItem(
            id = row.optString("id"), subject = row.optString("subject"), day = row.optString("day"),
            startTime = row.optString("start_time"), endTime = row.optString("end_time"),
            room = row.optString("room"), teacher = row.optString("teacher"), note = row.optString("note"))
        }
    }
    fun subjectId(name: String): String = subjects.firstOrNull { it.optString("name").equals(name, ignoreCase = true) }
        ?.optString("id")?.takeIf { it.isNotBlank() }
        ?: throw IllegalArgumentException("Tambahkan dan pilih mata pelajaran terlebih dahulu.")
    fun navigateTo(destination: Screen, isBack: Boolean = false) {
        navigatingBack = isBack
        screen = destination
    }
    fun back() {
        navigateTo(
            backDestination(screen, returnFromTask, returnFromGroup, returnFromGroups, returnFromAddTask),
            isBack = true
        )
    }
    fun createTaskMulti(title: String, subject: String, deadline: String, urgent: Boolean,
                        attachments: List<TaskAttachmentItem>, description: String, notes: String, inGroup: Boolean) {
        work {
            require(title.isNotBlank()) { "Judul tugas wajib diisi." }
            if (inGroup) {
                val activeGroup = groups.firstOrNull { it.optString("id") == groupId }
                require(activeGroup != null && activeGroup.optString("owner_id") == uid) {
                    "Hanya Ketua Kelompok (Owner) yang dapat menambah tugas kelompok."
                }
            }
            val body = json("title" to title.trim(), "subjectId" to subjectId(subject),
                "deadline" to TaskDateUtils.normalizeDeadline(deadline), "priority" to urgent,
                "description" to description, "notes" to notes, "groupId" to if (inGroup) groupId else null,
                "assigneeIds" to listOf(uid))
            if (attachments.isNotEmpty()) {
                val attArray = org.json.JSONArray()
                for (att in attachments) {
                    val uri = att.uri ?: continue
                    attArray.put(repository.attachment(uri, att.name))
                }
                if (attArray.length() > 0) body.put("attachments", attArray)
            }
            val result = repository.request("POST", "/tasks", body)
            refreshAfterSave()
            val createdId = result.optString("id")
            if (createdId.isNotBlank()) {
                taskId = createdId
                subjectName = subject
                returnFromTask = if (inGroup) Screen.GROUP_DETAIL else Screen.TASK_DETAIL
                screen = Screen.TASK_EDIT
            } else {
                subjectName = subject
                navigateTo(if (inGroup) Screen.GROUP_DETAIL else Screen.TASK_DETAIL)
            }
        }
    }
    fun createTask(title: String, subject: String, deadline: String, urgent: Boolean, uri: String?, name: String?,
                   description: String, notes: String, inGroup: Boolean) {
        val list = if (uri != null) listOf(TaskAttachmentItem(uri = uri, name = name ?: "lampiran")) else emptyList()
        createTaskMulti(title, subject, deadline, urgent, list, description, notes, inGroup)
    }
    fun logout() { work { repository.logout(); screen = Screen.LOGIN; groupId = ""; taskId = ""; inviteLink = "" } }
    fun openGroup(id: String) {
        returnFromGroup = groupReturnDestination(screen)
        groupId = id
        val code = groups.firstOrNull { it.optString("id") == id }?.optString("invite_code").orEmpty()
        inviteLink = if (code.isNotBlank()) "jadwalstudio://join/$code" else ""
        screen = Screen.GROUP_DETAIL
    }
    fun openAttachmentById(id: String, owningTaskId: String = "") {
        work {
            val (file, mime) = repository.downloadAttachment(id, owningTaskId)
            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
            val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(intent, "Buka lampiran"))
        }
    }
    fun openSubjectTaskAttachment(task: SubjectTaskItem) {
        val list = task.effectiveAttachments()
        val matchedAttId = list.firstOrNull {
            (!task.attachedImageUri.isNullOrBlank() && it.uri == task.attachedImageUri) ||
                (!task.attachedImageName.isNullOrBlank() && it.name == task.attachedImageName)
        }?.id?.takeIf { it.isNotBlank() } ?: list.firstOrNull()?.id?.takeIf { it.isNotBlank() }
        val localUriStr = task.attachedImageUri
        if (!localUriStr.isNullOrBlank()) {
            val parsed = android.net.Uri.parse(localUriStr)
            if (parsed.scheme == "file" && parsed.path != null) {
                val file = java.io.File(parsed.path!!)
                if (file.exists()) {
                    val mime = android.webkit.MimeTypeMap.getSingleton()
                        .getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
                    val shareUri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_VIEW).setDataAndType(shareUri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                "Buka lampiran"
                            )
                        )
                    }
                    return
                }
            }
        }
        openAttachmentById(matchedAttId ?: task.id, task.id)
    }
    fun openGroups() { returnFromGroups = screen; screen = Screen.GROUPS }
    fun openAddTask() { returnFromAddTask = screen; screen = Screen.ADD_TASK_CHOICE }
    fun join(code: String, onJoined: () -> Unit = {}) { mutate("POST", "/groups/join", json("token" to code)) {
        onJoined(); onInviteConsumed()
        val gid = it.optString("id")
        if (gid.isNotBlank()) openGroup(gid)
    } }

    LaunchedEffect(pendingRecoveryToken) {
        if (pendingRecoveryToken.isNotBlank()) {
            recoveryAccessToken = pendingRecoveryToken
            onRecoveryConsumed()
            screen = Screen.RESET_PASSWORD
        }
    }

    LaunchedEffect(pendingInvite, repository.signedIn) {
        if (pendingInvite.isNotBlank() && repository.signedIn && screen != Screen.SPLASH) screen = Screen.GROUPS
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (pendingTestNotification) {
            pendingTestNotification = false
            if (granted && ReminderScheduler.sendTestNotification(context)) {
                message = "Notifikasi tes berhasil dikirim! Cek bilah notifikasi HP kamu."
            } else if (!granted) {
                message = "Izin notifikasi belum diaktifkan. Aktifkan di Pengaturan Aplikasi."
            }
        }
    }

    fun postUpdateNotification(update: AppUpdate) {
        if (lastNotifiedVersionCode >= update.versionCode) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "jadwalstudio_updates"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Pembaruan Aplikasi",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi saat versi baru JadwalStudio tersedia"
                }
                nm.createNotificationChannel(channel)
            }
            val tapIntent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pendingIntent = PendingIntent.getActivity(
                context,
                update.versionCode,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                android.app.Notification.Builder(context, channelId)
            } else {
                @Suppress("DEPRECATION")
                android.app.Notification.Builder(context)
            }
            val notif = builder
                .setSmallIcon(R.drawable.logo_header)
                .setContentTitle("Update JadwalStudio v${update.versionName} tersedia")
                .setContentText(update.changelog.ifBlank { "Ketuk untuk mengunduh versi terbaru." })
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
            nm.notify(9100 + update.versionCode, notif)
            lastNotifiedVersionCode = update.versionCode
        }
    }

    suspend fun runUpdateCheck(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdateCheckMs < 15_000L) return
        val update = repository.checkForUpdate()
        lastUpdateCheckMs = System.currentTimeMillis()
        if (update != null && (force || update.isMandatory || update.versionCode > dismissedVersionCode)) {
            availableUpdate = update
            postUpdateNotification(update)
        }
    }

    LaunchedEffect(screen) {
        if (screen == Screen.HOME && !askedNotificationPermission && Build.VERSION.SDK_INT >= 33) {
            askedNotificationPermission = true
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun launchApkInstaller(apkFile: java.io.File) {
        if (!apkFile.exists()) {
            updateDownloadError = "File update tidak ditemukan, silakan coba ulang."
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            pendingInstallApkPath = apkFile.absolutePath
            message = "Aktifkan izin \"Izinkan instalasi aplikasi\" untuk JadwalStudio, lalu kembali ke aplikasi agar pembaruan langsung dipasang."
            runCatching {
                val permIntent = Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    android.net.Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
            }
            return
        }
        runCatching {
            val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.files", apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        }.onFailure { err ->
            updateDownloadError = err.message ?: "Gagal membuka installer pembaruan."
        }
    }

    fun startInAppUpdate(update: AppUpdate) {
        if (update.apkUrl.isBlank()) {
            updateDownloadError = "Tautan file pembaruan belum tersedia."
            return
        }
        isDownloadingUpdate = true
        updateDownloadError = null
        updateDownloadProgress = 0f
        scope.launch {
            try {
                val targetFile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val dir = java.io.File(context.cacheDir, "updates").apply { mkdirs() }
                    dir.listFiles()?.forEach { if (it.name.endsWith(".apk")) it.delete() }
                    val dest = java.io.File(dir, "JadwalStudio-v${update.versionName}.apk")
                    val conn = java.net.URL(update.apkUrl).openConnection() as java.net.HttpURLConnection
                    conn.instanceFollowRedirects = true
                    conn.connectTimeout = 15000
                    conn.readTimeout = 30000
                    conn.connect()
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        conn.disconnect()
                        throw IllegalStateException("Server unduhan gagal merespons ($code).")
                    }
                    val total = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                    var downloaded = 0L
                    conn.inputStream.use { input ->
                        dest.outputStream().use { output ->
                            val buf = ByteArray(16 * 1024)
                            var read = input.read(buf)
                            while (read != -1) {
                                output.write(buf, 0, read)
                                downloaded += read
                                if (total > 0L) {
                                    updateDownloadProgress = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    updateDownloadProgress = null
                                }
                                read = input.read(buf)
                            }
                        }
                    }
                    conn.disconnect()
                    require(dest.length() > 100_000L) { "File pembaruan tidak lengkap." }
                    dest
                }
                isDownloadingUpdate = false
                updateDownloadProgress = 1f
                launchApkInstaller(targetFile)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                isDownloadingUpdate = false
                updateDownloadProgress = null
                updateDownloadError = e.message ?: "Gagal mengunduh pembaruan."
            }
        }
    }

    val activityLifecycle = (context as? LifecycleOwner)?.lifecycle
    DisposableEffect(activityLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reminderClockTick++
                if (pendingInstallApkPath.isNotBlank() &&
                    (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls())
                ) {
                    val file = java.io.File(pendingInstallApkPath)
                    pendingInstallApkPath = ""
                    launchApkInstaller(file)
                }
                scope.launch { runUpdateCheck(force = false) }
            }
        }
        activityLifecycle?.addObserver(observer)
        onDispose { activityLifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        runUpdateCheck(force = true)
    }

    LaunchedEffect(repository.signedIn) {
        if (repository.signedIn) {
            try { repository.refresh() }
            catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                message = error.message
                if (!repository.signedIn) screen = Screen.LOGIN
            }
        }
    }
    LaunchedEffect(repository.signedIn, tasks, schedules, calendarEvents.toList(), reminderPrefs) {
        if (repository.signedIn) {
            ReminderScheduler.syncAll(context, tasks, schedules, calendarEvents.toList(), reminderPrefs)
        } else {
            ReminderScheduler.syncAll(context, emptyList(), emptyList(), emptyList(), reminderPrefs)
        }
    }
    LaunchedEffect(pendingNotificationTaskId, pendingNotificationSchedule, repository.signedIn, rawTasks) {
        if (!repository.signedIn) return@LaunchedEffect
        if (pendingNotificationTaskId.isNotBlank() && rawTasks.any { it.optString("id") == pendingNotificationTaskId }) {
            taskId = pendingNotificationTaskId
            returnFromTask = Screen.HOME
            navigateTo(Screen.TASK_EDIT)
            onNotificationRouteConsumed()
        } else if (pendingNotificationSchedule) {
            navigateTo(Screen.SCHEDULE)
            onNotificationRouteConsumed()
        }
    }
    val reminderAlerts = remember(repository.signedIn, tasks, schedules, calendarEvents.toList(), reminderPrefs, reminderClockTick) {
        if (!repository.signedIn) emptyList()
        else ReminderPlanner.buildInAppAlerts(
            tasks = tasks,
            schedules = schedules,
            events = calendarEvents.toList(),
            prefs = reminderPrefs,
            nowMillis = System.currentTimeMillis()
        )
    }
    BackHandler(enabled = screen !in listOf(Screen.HOME, Screen.SPLASH, Screen.ONBOARDING, Screen.LOGIN) && !busy) { back() }

    CompositionLocalProvider(LocalHeaderUser provides HeaderUser(
        name = user.optString("name", ""),
        email = user.optString("email", ""),
        onRefresh = { work { repository.refresh() } },
        photo = user.optString("photo"),
        onPhotoSelected = { uri -> work { repository.updatePhoto(uri); refreshAfterSave() } },
        notificationsReady = repository.signedIn,
        alerts = reminderAlerts,
        reminderPrefs = reminderPrefs,
        onUpdateReminderPrefs = { updated ->
            reminderPrefs = updated
            ReminderScheduler.savePreferences(context, updated)
        },
        onSendTestNotification = {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                pendingTestNotification = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (ReminderScheduler.sendTestNotification(context)) {
                message = "Notifikasi tes berhasil dikirim! Cek bilah notifikasi HP kamu."
            } else {
                message = "Gagal mengirim notifikasi tes."
            }
        },
        onOpenTaskFromAlert = { id ->
            taskId = id
            returnFromTask = if (screen in listOf(Screen.HOME, Screen.TASKS, Screen.SCHEDULE)) screen else Screen.HOME
            navigateTo(Screen.TASK_EDIT)
        },
        onOpenScheduleFromAlert = {
            navigateTo(Screen.SCHEDULE)
        },
        onCheckUpdate = {
            work {
                val update = repository.checkForUpdate()
                lastUpdateCheckMs = System.currentTimeMillis()
                if (update != null) {
                    availableUpdate = update
                    postUpdateNotification(update)
                } else {
                    message = "Aplikasi Anda sudah versi terbaru (v${repository.installedVersionName()})."
                }
            }
        }
    )) {
        Box(Modifier.fillMaxSize()) {
                val mainTabs = remember { setOf(Screen.HOME, Screen.TASKS, Screen.SCHEDULE) }
                var mountedTabs by remember { mutableStateOf(setOf(Screen.HOME)) }
                var activeTabScreen by rememberSaveable { mutableStateOf(Screen.HOME) }
                if (screen in mainTabs) {
                    activeTabScreen = screen
                    if (screen !in mountedTabs) mountedTabs = mountedTabs + screen
                }
                LaunchedEffect(repository.signedIn) {
                    if (repository.signedIn && mountedTabs.size < 3) {
                        kotlinx.coroutines.delay(180L)
                        mountedTabs = mainTabs
                    } else if (!repository.signedIn) {
                        mountedTabs = setOf(Screen.HOME)
                        activeTabScreen = Screen.HOME
                    }
                }
                val activeStage = if (screen in mainTabs) Screen.HOME else screen
                SideEffect { navigatingBack = false }
                if (subjects.isEmpty() && activeStage in listOf(Screen.ADD_TASK_INDIVIDUAL, Screen.ADD_TASK_GROUP, Screen.ADD_SCHEDULE)) {
                    StudioPage("Tambahkan Mata Pelajaran", { back() }) {
                        Text("Buat mata pelajaran terlebih dahulu agar tugas dan jadwal terhubung dengan pelajaran yang benar.")
                        Button(onClick = { navigateTo(Screen.TASKS) }, modifier = Modifier.fillMaxWidth()) { Text("Tambahkan Mata Pelajaran") }
                    }
                } else when (activeStage) {
                    Screen.SPLASH -> SplashScreen {
                        val nextScreen = when {
                            repository.signedIn -> if (pendingInvite.isNotBlank()) Screen.GROUPS else Screen.HOME
                            repository.hasSeenOnboarding -> Screen.LOGIN
                            else -> Screen.ONBOARDING
                        }
                        navigateTo(nextScreen)
                    }
                    Screen.ONBOARDING -> OnboardingScreen {
                        repository.markOnboardingSeen()
                        navigateTo(Screen.LOGIN)
                    }
                    Screen.LOGIN -> LoginScreen(
                        onLoginSuccess = { email, password, remember -> work { require(android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) { "Format email tidak valid." }; require(password.length >= 8) { "Password minimal 8 karakter." }; repository.login(email, password, remember); screen = Screen.HOME } },
                        onNavigateToRegister = { navigateTo(Screen.REGISTER) },
                        onNavigateToForgotPassword = { navigateTo(Screen.FORGOT_PASSWORD) })
                    Screen.FORGOT_PASSWORD -> ForgotPasswordScreen(
                        onNavigateBack = { back() },
                        onSendResetEmail = { email ->
                            work {
                                require(android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) { "Format email tidak valid." }
                                repository.request("POST", "/auth/forgot-password", json("email" to email))
                                recoveryEmail = email
                                navigateTo(Screen.OTP_RECOVERY)
                            }
                        }
                    )
                    Screen.OTP_RECOVERY -> OtpScreen(
                        email = recoveryEmail,
                        onBack = { back() },
                        onResendCode = {
                            work {
                                require(recoveryEmail.isNotBlank()) { "Email tidak ditemukan." }
                                repository.request("POST", "/auth/forgot-password", json("email" to recoveryEmail))
                                message = "Kode verifikasi dikirim ulang ke $recoveryEmail."
                            }
                        },
                        onSubmitOtp = { input ->
                            work {
                                val token = repository.verifyRecoveryInput(recoveryEmail, input)
                                recoveryAccessToken = token
                                navigateTo(Screen.RESET_PASSWORD)
                            }
                        }
                    )
                    Screen.RESET_PASSWORD -> ResetPasswordScreen(
                        onSubmitNewPassword = { newPass, confirmPass ->
                            work {
                                require(newPass.length >= 8) { "Kata sandi minimal 8 karakter." }
                                require(newPass == confirmPass) { "Konfirmasi kata sandi tidak sama." }
                                repository.completePasswordReset(recoveryAccessToken, newPass)
                                recoveryAccessToken = ""
                                message = "Kata sandi berhasil diperbarui! Silakan masuk dengan sandi barumu."
                                navigateTo(Screen.LOGIN, isBack = true)
                            }
                        }
                    )
                    Screen.REGISTER -> RegisterScreen(
                        onRegisterSuccess = { name, email, password, confirmation -> work {
                            require(name.isNotBlank()) { "Nama wajib diisi." }
                            require(android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) { "Format email tidak valid." }
                            require(password.length >= 8) { "Password minimal 8 karakter." }
                            require(password == confirmation) { "Konfirmasi password tidak sama." }
                            repository.register(name, email, password, confirmation)
                            screen = Screen.LOGIN
                            message = "Akun berhasil dibuat. Silakan masuk."
                        } }, onNavigateToLogin = { screen = Screen.LOGIN })
                    Screen.HOME -> {
                        Box(Modifier.fillMaxSize()) {
                            listOf(Screen.HOME, Screen.TASKS, Screen.SCHEDULE).forEach { tabScreen ->
                                if (tabScreen in mountedTabs) {
                                    val isSelected = activeTabScreen == tabScreen
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(if (isSelected) 1f else 0f)
                                            .graphicsLayer {
                                                alpha = if (isSelected) 1f else 0f
                                            }
                                            .pointerInput(isSelected) {
                                                if (!isSelected) {
                                                    awaitPointerEventScope {
                                                        while (true) {
                                                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        when (tabScreen) {
                                            Screen.HOME -> DashboardScreen(
                                                tasks = tasks,
                                                schedules = schedules,
                                                groups = groupPairs,
                                                onNavigateToTasks = { navigateTo(Screen.TASKS) },
                                                onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                                                onAddNewTask = { openAddTask() },
                                                onNavigateToGroupDetail = { id -> if (id.isNotBlank()) openGroup(id) else openGroups() },
                                                onOpenTask = { taskId = it; returnFromTask = Screen.HOME; navigateTo(Screen.TASK_EDIT) },
                                                onLogout = { logout() },
                                                showBottomBar = false
                                            )
                                            Screen.TASKS -> TaskScreen(
                                                tasks = tasks,
                                                subjectList = subjectNames,
                                                groups = groupPairs,
                                                onOpenGroup = { openGroup(it) },
                                                onAddSubject = { name, onSaved -> work {
                                                    repository.request("POST", "/subjects", json("name" to name))
                                                    onSaved(); refreshAfterSave()
                                                } },
                                                onOpenTask = { taskId = it; returnFromTask = Screen.TASKS; navigateTo(Screen.TASK_EDIT) },
                                                onDeleteSubject = { name -> work { repository.request("DELETE", "/subjects/${subjectId(name)}"); refreshAfterSave() } },
                                                onJoinGroupWithCode = { code, onJoined -> join(code, onJoined) },
                                                onNavigateToDashboard = { navigateTo(Screen.HOME) },
                                                onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                                                onNavigateToSubjectDetail = { subjectName = it; navigateTo(Screen.TASK_DETAIL) },
                                                onNavigateToGroupDetail = { openGroups() },
                                                onNavigateToAddTaskChoice = { openAddTask() },
                                                onDownloadAttachment = { t -> openSubjectTaskAttachment(t) },
                                                onLogout = { logout() },
                                                showBottomBar = false
                                            )
                                            else -> ScheduleScreen(
                                                onNavigateToDashboard = { navigateTo(Screen.HOME) },
                                                onNavigateToTasks = { navigateTo(Screen.TASKS) },
                                                onNavigateToAddSchedule = { editScheduleId = ""; navigateTo(Screen.ADD_SCHEDULE) },
                                                onNavigateToAddEvent = { date -> selectedCalendarDate = date; navigateTo(Screen.ADD_EVENT) },
                                                onEditSchedule = { editScheduleId = it.id; navigateTo(Screen.ADD_SCHEDULE) },
                                                onDeleteSchedule = { mutate("DELETE", "/schedules/$it") },
                                                scheduleList = schedules,
                                                eventList = calendarEvents,
                                                taskDeadlineList = deadlineAgendas,
                                                selectedDay = day,
                                                onDaySelected = { day = it },
                                                onLogout = { logout() },
                                                showBottomBar = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Screen.TASKS, Screen.SCHEDULE -> Unit
                    Screen.TASK_DETAIL -> TaskDetailScreen(
                        subjectName = subjectName,
                        tasks = individualTasks,
                        schedules = schedules,
                        onNavigateBack = { back() },
                        onNavigateToAddTask = { openAddTask() },
                        onNavigateToDashboard = { navigateTo(Screen.HOME) },
                        onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                        onToggleTaskComplete = { id -> mutate("PUT", "/tasks/$id", json("status" to if (tasks.first { it.id == id }.completed) "To Do" else "Done")) },
                        onDeleteTask = { mutate("DELETE", "/tasks/$it") },
                        onOpenTask = { taskId = it; returnFromTask = Screen.TASK_DETAIL; navigateTo(Screen.TASK_EDIT) },
                        onDownloadAttachment = { t -> openSubjectTaskAttachment(t) },
                        onRenameSubject = { newName, onSaved ->
                            work {
                                require(subjectNames.none { it.equals(newName, ignoreCase = true) && !it.equals(subjectName, ignoreCase = true) }) {
                                    "Mata pelajaran '$newName' sudah ada."
                                }
                                repository.request("PUT", "/subjects/${subjectId(subjectName)}", json("name" to newName))
                                subjectName = newName
                                onSaved()
                                refreshAfterSave()
                            }
                        },
                        showBottomBar = false
                    )
                    Screen.TASK_EDIT -> {
                        val task = rawTasks.firstOrNull { it.optString("id") == taskId }
                        if (task == null) StudioPage("Detail Tugas", { back() }) { Text("Tugas tidak tersedia. Muat ulang data atau kembali.") }
                        else {
                            var attRevision by remember(taskId) { mutableStateOf(0) }
                            var historyRevision by remember(taskId) { mutableStateOf(0) }
                            val localAtts = remember(taskId, attRevision, rawTasks) { repository.localAttachments(taskId) }
                            val localAtt = localAtts.firstOrNull()
                            val historyEntries = remember(taskId, historyRevision, rawTasks) {
                                repository.taskHistory(taskId, task.optString("created_at"))
                            }
                            var previewDialogTask by remember(taskId) { mutableStateOf<SubjectTaskItem?>(null) }
                            ConnectedTaskEditor(
                                task = task,
                                group = groups.firstOrNull { it.optString("id") == task.optString("group_id") },
                                userId = uid,
                                onBack = { back() },
                                onSave = { body, uri, name -> work {
                                    if (uri != null) body.put("attachment", repository.attachment(uri, name))
                                    repository.request("PUT", "/tasks/$taskId", body)
                                    refreshAfterSave()
                                    back()
                                } },
                                onSaveMulti = { body, newAttachments -> work {
                                    if (newAttachments.isNotEmpty()) {
                                        val attArray = org.json.JSONArray()
                                        for (att in newAttachments) {
                                            val uri = att.uri ?: continue
                                            attArray.put(repository.attachment(uri, att.name))
                                        }
                                        if (attArray.length() > 0) body.put("attachments", attArray)
                                    }
                                    repository.request("PUT", "/tasks/$taskId", body)
                                    refreshAfterSave()
                                    back()
                                } },
                                onOpenAttachment = { id -> openAttachmentById(id, taskId) },
                                onDelete = { mutate("DELETE", "/tasks/$taskId") { back() } },
                                localAttachment = localAtt,
                                localAttachments = localAtts,
                                onDeleteLocalAttachment = { attId ->
                                    repository.removeLocalAttachment(taskId, attId)
                                    attRevision++
                                },
                                historyEntries = historyEntries,
                                onAddHistory = { histTitle, histDate ->
                                    repository.addTaskHistory(taskId, histTitle, histDate)
                                    historyRevision++
                                },
                                onDeleteHistory = { entryId ->
                                    repository.removeTaskHistory(taskId, entryId)
                                    historyRevision++
                                },
                                onPreviewAttachment = { attName, attSize, pickedUri ->
                                    val combined = localAtts.map { loc ->
                                        TaskAttachmentItem(
                                            id = loc.optString("id"),
                                            uri = loc.optString("fileUri").takeIf { it.isNotBlank() },
                                            name = loc.optString("name", "Lampiran Tugas"),
                                            sizeBytes = loc.optLong("size", 0L)
                                        )
                                    }.toMutableList()
                                    val targetUri = pickedUri ?: localAtt?.optString("fileUri")
                                    val targetName = attName ?: localAtt?.optString("name") ?: "Lampiran Tugas"
                                    val targetSize = if (attSize > 0L) attSize else localAtt?.optLong("size", 0L) ?: 0L
                                    if (targetUri != null && combined.none { it.uri == targetUri }) {
                                        combined += TaskAttachmentItem(id = targetUri, uri = targetUri, name = targetName, sizeBytes = targetSize)
                                    }
                                    previewDialogTask = SubjectTaskItem(
                                        id = taskId,
                                        title = task.optString("title", "Tugas"),
                                        isUrgent = task.optInt("priority") == 1,
                                        isGroup = task.optString("group_id").isNotBlank() && task.optString("group_id") != "null",
                                        due = task.optString("deadline"),
                                        completed = task.optString("status") == "Done",
                                        subject = task.optString("subject"),
                                        attachedImageUri = targetUri,
                                        attachedImageName = targetName,
                                        attachedSizeBytes = targetSize,
                                        attachments = combined,
                                        status = task.optString("status"),
                                        description = task.optString("description"),
                                        notes = task.optString("notes")
                                    )
                                }
                            )
                            if (previewDialogTask != null) {
                                TaskImagePreviewDialog(
                                    task = previewDialogTask!!,
                                    initialAttachmentId = previewDialogTask!!.attachedImageUri,
                                    onDismiss = { previewDialogTask = null },
                                    onDownloadAttachment = { previewTask ->
                                        val uriStr = previewTask.attachedImageUri
                                        if (!uriStr.isNullOrBlank() && uriStr.startsWith("content://")) {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW)
                                                    .setDataAndType(android.net.Uri.parse(uriStr), context.contentResolver.getType(android.net.Uri.parse(uriStr)) ?: "*/*")
                                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                context.startActivity(Intent.createChooser(intent, "Buka lampiran"))
                                            }
                                        } else {
                                            openSubjectTaskAttachment(previewTask)
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Screen.ADD_TASK_CHOICE -> AddTaskChoiceScreen({ back() }, { screen = Screen.ADD_TASK_INDIVIDUAL }, { openGroups() })
                    Screen.ADD_TASK_INDIVIDUAL -> AddIndividualTaskScreen(onNavigateBack = { back() }, availableSubjects = subjectNames,
                        onSaveWithAttachments = { a,b,c,d,atts,g,h -> createTaskMulti(a,b,c,d,atts,g,h,false) })
                    Screen.ADD_TASK_GROUP -> if (group?.optString("owner_id") == uid) {
                        AddGroupTaskScreen(onNavigateBack = { back() }, availableSubjects = subjectNames,
                            onNavigateToNextWithAttachments = { a,b,c,d,atts,g,h -> createTaskMulti(a,b,c,d,atts,g,h,true) })
                    } else {
                        StudioPage("Tambah Tugas Kelompok", { back() }) {
                            Text("Hanya Ketua Kelompok (Owner) yang dapat menambahkan tugas kelompok.")
                        }
                    }
                    Screen.GROUPS -> GroupHubScreen(
                        groups = groups,
                        onBack = { back() },
                        onCreate = { navigateTo(Screen.CREATE_GROUP) },
                        onOpen = { openGroup(it) },
                        onJoin = { join(it) },
                        initialInvite = pendingInvite,
                        tasks = tasks,
                        currentUserId = uid
                    )
                    Screen.CREATE_GROUP -> CreateGroupScreen(onNavigateBack = { back() }, availableSubjects = subjectNames,
                        onCreateGroupSuccess = { name, description -> mutate("POST", "/groups", json("name" to name, "description" to description)) {
                            openGroup(it.getString("id"))
                            val code = it.optString("inviteToken").ifBlank { it.optString("invite_code") }
                            if (code.isNotBlank()) inviteLink = "jadwalstudio://join/$code"
                        } })
                    Screen.GROUP_DETAIL -> if (group != null) ConnectedGroupDetail(group, rawTasks.filter { it.optString("group_id") == groupId }, uid,
                        { back() }, { navigateTo(Screen.ADD_TASK_GROUP) },
                        { taskId = it; returnFromTask = Screen.GROUP_DETAIL; navigateTo(Screen.TASK_EDIT) },
                        { navigateTo(Screen.GROUP_MEMBERS) }, { navigateTo(Screen.GROUP_INVITE) }, { navigateTo(Screen.GROUP_LOGS) },
                        { navigateTo(Screen.TRANSFER_OWNERSHIP) },
                        { navigateTo(Screen.ALL_GROUP_TASKS) },
                        { navigateTo(Screen.HOME) }, { navigateTo(Screen.TASKS, isBack = true) }, { navigateTo(Screen.SCHEDULE) },
                        showBottomBar = false)
                        else StudioPage("Kelompok", { back() }) { Text("Kelompok tidak tersedia atau akses telah dicabut.") }
                    Screen.ALL_GROUP_TASKS -> {
                        val memberInitials = (group?.items("members") ?: emptyList()).map {
                            it.optString("name", "U").take(1).uppercase()
                        }
                        val groupTaskItems = rawTasks.filter { it.optString("group_id") == groupId }.map { row ->
                            val statusText = when (row.optString("status")) {
                                "Done" -> "Selesai"
                                "In Progress", "Review" -> "On Progress"
                                else -> "Belum Dimulai"
                            }
                            GroupTaskDetailItem(
                                id = row.optString("id"),
                                title = row.optString("title"),
                                subject = row.optString("subject"),
                                date = row.optString("deadline"),
                                status = statusText,
                                members = memberInitials.take(3),
                                extraMembersCount = (memberInitials.size - 3).coerceAtLeast(0)
                            )
                        }
                        AllGroupTasksScreen(
                            tasks = groupTaskItems,
                            onNavigateBack = { back() },
                            onOpenTask = { id -> taskId = id; returnFromTask = Screen.ALL_GROUP_TASKS; navigateTo(Screen.TASK_EDIT) },
                            onNavigateToDashboard = { navigateTo(Screen.HOME) },
                            onNavigateToTasks = { navigateTo(Screen.TASKS, isBack = true) },
                            onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) }
                        )
                    }
                    Screen.GROUP_MEMBERS -> if (group != null) ConnectedMembersScreen(
                        group = group, userId = uid, onBack = { back() },
                        onInvite = { screen = Screen.GROUP_INVITE },
                        onTransferOwnership = { screen = Screen.TRANSFER_OWNERSHIP },
                        onRemove = { mutate("DELETE", "/groups/$groupId/members/$it") }
                    ) else StudioPage("Anggota Kelompok", { back() }) { Text("Kelompok tidak tersedia atau akses telah dicabut.") }
                    Screen.GROUP_INVITE -> if (group?.optString("owner_id") == uid) {
                        val currentInvite = inviteLink.ifBlank {
                            group.optString("invite_code").takeIf { it.isNotBlank() }?.let { "jadwalstudio://join/$it" } ?: ""
                        }
                        ConnectedInviteScreen(currentInvite, { back() },
                            { mutate("POST", "/groups/$groupId/invite") {
                                val code = it.optString("inviteToken").ifBlank { it.optString("invite_code") }
                                if (code.isNotBlank()) inviteLink = "jadwalstudio://join/$code"
                            } },
                            { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, currentInvite), "Bagikan undangan")) },
                            { (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Undangan JadwalStudio", currentInvite)); message = "Link disalin." })
                    } else {
                        StudioPage("Invite Link", { back() }) {
                            Text("Hanya Ketua Kelompok (Owner) yang dapat mengelola tautan undangan.")
                        }
                    }
                    Screen.TRANSFER_OWNERSHIP -> {
                        val ownerId = group?.optString("owner_id").orEmpty()
                        val groupTaskList = rawTasks.filter { it.optString("group_id") == groupId }
                        val doneGroupTasks = groupTaskList.count { it.optString("status") == "Done" }
                        val totalGroupTasks = groupTaskList.size
                        val defaultPct = if (totalGroupTasks > 0) (doneGroupTasks * 100) / totalGroupTasks else 0
                        val memberList = (group?.items("members") ?: emptyList()).map { m ->
                            val mid = m.optString("id")
                            val isOwnerRole = if (ownerId.isNotBlank()) mid == ownerId else m.optString("role").equals("owner", ignoreCase = true)
                            TransferMemberItem(
                                userId = mid,
                                name = m.optString("name", "Anggota"),
                                role = if (isOwnerRole) "owner" else "member",
                                completedTasks = m.optInt("finished", doneGroupTasks),
                                totalTasks = m.optInt("assigned", totalGroupTasks),
                                contributionPercent = m.optInt("contribution", defaultPct)
                            )
                        }
                        TransferOwnershipScreen(
                            groupName = group?.optString("name") ?: "Kelompok",
                            members = memberList,
                            currentUserId = uid,
                            onNavigateBack = { back() },
                            onTransferOwnership = { targetId, targetName ->
                                mutate("POST", "/groups/$groupId/transfer-ownership", json("newOwnerId" to targetId)) {
                                    message = "Kepemilikan kelompok berhasil dialihkan ke $targetName."
                                    back()
                                }
                            },
                            onDeleteGroup = {
                                mutate("DELETE", "/groups/$groupId") {
                                    message = "Kelompok berhasil dihapus."
                                    screen = Screen.GROUPS
                                }
                            }
                        )
                    }
                    Screen.GROUP_LOGS -> {
                        val isOwnerOfGroup = group?.optString("owner_id") == uid
                        val logs = state.items("logs").filter { it.optString("group_id") == groupId }.mapIndexed { index, row ->
                            GroupLogItem(id = row.optString("id"), groupName = group?.optString("name") ?: "", meetingNumber = "Meeting #${index + 1}",
                                date = row.optString("date"), attendees = row.optString("attendees"), decisions = row.optString("decisions"),
                                actionItems = row.optString("action_items"), nextMeetingDate = row.optString("next_meeting_date"),
                                canDelete = isOwnerOfGroup)
                        }
                        GroupLogScreen(
                            groupName = group?.optString("name") ?: "",
                            subjectName = group?.optString("subject_name", "") ?: "",
                            logs = logs,
                            onAddLog = { log, onSaved -> work {
                                require(isOwnerOfGroup) { "Hanya Ketua Kelompok (Owner) yang dapat mencatat notulensi rapat." }
                                repository.request("POST", "/groups/$groupId/logs", json("date" to TaskDateUtils.normalizeDeadline(log.date),
                                    "attendees" to log.attendees, "decisions" to log.decisions, "actionItems" to log.actionItems,
                                    "nextMeetingDate" to TaskDateUtils.normalizeDeadline(log.nextMeetingDate)))
                                if (log.nextMeetingDate.isNotBlank()) {
                                    val parts = log.nextMeetingDate.split(" ")
                                    calendarEvents.add(
                                        CalendarEventItem(
                                            title = "${log.meetingNumber} - ${group?.optString("name") ?: "Kelompok"}",
                                            scope = "group",
                                            groupId = groupId,
                                            groupName = group?.optString("name") ?: "",
                                            eventDate = parts.firstOrNull() ?: log.nextMeetingDate,
                                            startTime = parts.getOrNull(1) ?: "14:00",
                                            marker = "#498EE2",
                                            notes = "Pertemuan lanjutan dari ${log.meetingNumber}"
                                        )
                                    )
                                    saveCalendarEvents()
                                }
                                onSaved()
                                refreshAfterSave()
                            } },
                            onDeleteLog = { if (isOwnerOfGroup) mutate("DELETE", "/logs/$it") },
                            onNavigateBack = { back() },
                            onNavigateToDashboard = { navigateTo(Screen.HOME) },
                            onNavigateToTasks = { navigateTo(Screen.TASKS, isBack = true) },
                            onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                            showBottomBar = false,
                            canManageLogs = isOwnerOfGroup
                        )
                    }
                    Screen.ADD_EVENT -> {
                        AddEventScreen(
                            onNavigateBack = { back() },
                            availableGroups = groupPairs,
                            initialDate = selectedCalendarDate.ifBlank { null },
                            onSaveEvent = { newEvent ->
                                calendarEvents.add(newEvent)
                                saveCalendarEvents()
                                message = "Event \"${newEvent.title}\" berhasil disimpan di kalender."
                                back()
                            }
                        )
                    }
                    Screen.ADD_SCHEDULE -> AddScheduleScreen(availableSubjects = subjectNames,
                        scheduleToEdit = schedules.firstOrNull { it.id == editScheduleId }, existingSchedules = schedules,
                        onNavigateBack = { back() }, onSaveSchedule = { schedule -> work {
                            repository.request(if (editScheduleId.isEmpty()) "POST" else "PUT",
                                if (editScheduleId.isEmpty()) "/schedules" else "/schedules/$editScheduleId",
                                json("subjectId" to subjectId(schedule.subject), "day" to schedule.day, "startTime" to schedule.startTime,
                                    "endTime" to schedule.endTime, "room" to schedule.room, "teacher" to schedule.teacher, "note" to schedule.note))
                            refreshAfterSave(); day = schedule.day; navigateTo(Screen.SCHEDULE, isBack = true)
                        } })
                }

                val bottomNavTab = when (screen) {
                    Screen.HOME -> BottomNavTab.DASHBOARD
                    Screen.TASKS, Screen.TASK_DETAIL, Screen.GROUPS, Screen.GROUP_DETAIL, Screen.GROUP_LOGS -> BottomNavTab.TUGAS
                    Screen.SCHEDULE -> BottomNavTab.JADWAL
                    else -> null
                }
                if (bottomNavTab != null) {
                    val activeTab = bottomNavTab
                    AppBottomNavigationBar(
                        selectedTab = activeTab,
                        onNavigateToDashboard = { if (screen != Screen.HOME) navigateTo(Screen.HOME) },
                        onNavigateToTasks = {
                            when (screen) {
                                Screen.TASKS -> Unit
                                Screen.TASK_DETAIL, Screen.GROUPS, Screen.GROUP_DETAIL, Screen.GROUP_LOGS -> navigateTo(Screen.TASKS, isBack = true)
                                else -> navigateTo(Screen.TASKS)
                            }
                        },
                        onNavigateToSchedule = { if (screen != Screen.SCHEDULE) navigateTo(Screen.SCHEDULE) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
        }
    }

    if (message != null) AlertDialog(onDismissRequest = { message = null }, title = { Text("JadwalStudio") },
        text = { Text(message!!) }, confirmButton = { TextButton(onClick = { message = null }) { Text("Mengerti") } })
    if (busy) Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = MaterialTheme.shapes.large) {
            Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(28.dp)); Text("Memproses…")
            }
        }
    }

    if (availableUpdate != null) {
        val update = availableUpdate!!
        AppUpdateDialog(
            update = update,
            onDismiss = {
                if (!update.isMandatory && !isDownloadingUpdate) {
                    dismissedVersionCode = update.versionCode
                    availableUpdate = null
                    updateDownloadError = null
                    updateDownloadProgress = null
                }
            },
            onUpdate = { startInAppUpdate(update) },
            isDownloading = isDownloadingUpdate,
            downloadProgress = updateDownloadProgress,
            downloadError = updateDownloadError
        )
    }
}
