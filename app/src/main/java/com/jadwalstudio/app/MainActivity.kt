package com.jadwalstudio.app

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import com.jadwalstudio.app.data.*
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

enum class Screen { SPLASH, ONBOARDING, LOGIN, REGISTER, HOME, TASKS, TASK_DETAIL, TASK_EDIT,
    ADD_TASK_CHOICE, ADD_TASK_INDIVIDUAL, ADD_TASK_GROUP, CREATE_GROUP, GROUPS, GROUP_DETAIL,
    GROUP_MEMBERS, GROUP_INVITE, GROUP_LOGS, SCHEDULE, ADD_SCHEDULE, ADD_EVENT, TRANSFER_OWNERSHIP }

class StudioModel(application: Application) : AndroidViewModel(application) {
    val repository = StudioRepository(application)
    var pendingInvite by mutableStateOf("")
}

class MainActivity : ComponentActivity() {
    private lateinit var model: StudioModel
    private fun acceptInvite(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "jadwalstudio" && uri.host == "join") {
            val token = uri.lastPathSegment.orEmpty()
            if (token.matches(Regex("^[A-Za-z0-9_-]{20,100}$"))) model.pendingInvite = token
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
        setContent { JadwalStudioTheme { AppNavigation(model.repository, model.pendingInvite) { model.pendingInvite = "" } } }
    }
}

@Composable
fun AppNavigation(repository: StudioRepository, pendingInvite: String = "", onInviteConsumed: () -> Unit = {}) {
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
    var checkedUpdateOnStart by rememberSaveable { mutableStateOf(false) }
    var selectedCalendarDate by rememberSaveable { mutableStateOf("") }
    val calendarEvents = remember {
        mutableStateListOf(
            CalendarEventItem(
                id = "evt-1",
                title = "Rapat Kelompok: Diskusi Bab 3",
                scope = "group",
                groupName = "Project Website Sekolah (PPLG)",
                eventDate = "2026-11-04",
                startTime = "14:00",
                endTime = "15:30",
                marker = "#498EE2",
                notes = "Membahas pembagian modul arsitektur Supabase Cloud dan finalisasi dokumen laporan Bab 3."
            )
        )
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
    val user = state.optJSONObject("user") ?: JSONObject()
    val uid = user.optString("id")
    val groups = state.items("groups")
    val group = groups.firstOrNull { it.getString("id") == groupId }
    val rawTasks = state.items("tasks")
    val tasks = rawTasks.map { row ->
        val gid = row.optString("group_id").takeUnless { it.isEmpty() || it == "null" }
        SubjectTaskItem(id = row.getString("id"), title = row.getString("title"), isUrgent = row.optInt("priority") == 1,
            isGroup = gid != null, due = row.optString("deadline"), completed = row.getString("status") == "Done",
            subject = row.getString("subject"), status = row.getString("status"), groupId = gid,
            attachedImageName = row.items("attachments").firstOrNull()?.optString("name"),
            groupName = groups.firstOrNull { it.getString("id") == gid }?.getString("name") ?: "",
            description = row.optString("description"), notes = row.optString("notes"))
    }
    val subjects = state.items("subjects")
    val subjectNames = remember(state) { mutableStateListOf<String>().apply { addAll(subjects.map { it.getString("name") }) } }
    val schedules = state.items("schedules").map { row -> ScheduleItem(
        id = row.getString("id"), subject = row.getString("subject"), day = row.getString("day"),
        startTime = row.getString("start_time"), endTime = row.getString("end_time"),
        room = row.optString("room"), teacher = row.optString("teacher"), note = row.optString("note"))
    }
    fun subjectId(name: String): String = subjects.firstOrNull { it.getString("name") == name }?.getString("id")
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
    fun createTask(title: String, subject: String, deadline: String, urgent: Boolean, uri: String?, name: String?,
                   description: String, notes: String, inGroup: Boolean) {
        work {
            require(title.isNotBlank()) { "Judul tugas wajib diisi." }
            val body = json("title" to title.trim(), "subjectId" to subjectId(subject),
                "deadline" to TaskDateUtils.normalizeDeadline(deadline), "priority" to urgent,
                "description" to description, "notes" to notes, "groupId" to if (inGroup) groupId else null,
                "assigneeIds" to listOf(uid))
            if (uri != null) body.put("attachment", repository.attachment(uri, name))
            val result = repository.request("POST", "/tasks", body)
            refreshAfterSave()
            taskId = result.getString("id")
            subjectName = subject
            returnFromTask = if (inGroup) Screen.GROUP_DETAIL else Screen.TASK_DETAIL
            screen = Screen.TASK_EDIT
        }
    }
    fun logout() { work { repository.logout(); screen = Screen.LOGIN; groupId = ""; taskId = ""; inviteLink = "" } }
    fun openGroup(id: String) {
        returnFromGroup = groupReturnDestination(screen)
        groupId = id; inviteLink = ""; screen = Screen.GROUP_DETAIL
    }
    fun openGroups() { returnFromGroups = screen; screen = Screen.GROUPS }
    fun openAddTask() { returnFromAddTask = screen; screen = Screen.ADD_TASK_CHOICE }
    fun join(code: String, onJoined: () -> Unit = {}) { mutate("POST", "/groups/join", json("token" to code)) {
        onJoined(); onInviteConsumed(); openGroup(it.getString("id"))
    } }

    LaunchedEffect(pendingInvite, repository.signedIn) {
        if (pendingInvite.isNotBlank() && repository.signedIn && screen != Screen.SPLASH) screen = Screen.GROUPS
    }

    LaunchedEffect(Unit) {
        if (!checkedUpdateOnStart) {
            checkedUpdateOnStart = true
            val update = repository.checkForUpdate()
            if (update != null) {
                availableUpdate = update
            }
        }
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
    BackHandler(enabled = screen !in listOf(Screen.HOME, Screen.SPLASH, Screen.ONBOARDING, Screen.LOGIN) && !busy) { back() }

    CompositionLocalProvider(LocalHeaderUser provides HeaderUser(
        name = user.optString("name", ""),
        email = user.optString("email", ""),
        onRefresh = { work { repository.refresh() } },
        photo = user.optString("photo"),
        onPhotoSelected = { uri -> work { repository.updatePhoto(uri); refreshAfterSave() } },
        onCheckUpdate = {
            work {
                val update = repository.checkForUpdate()
                if (update != null) {
                    availableUpdate = update
                } else {
                    message = "Aplikasi Anda sudah versi terbaru (v${BuildConfig.VERSION_NAME})."
                }
            }
        }
    )) {
        Box(Modifier.fillMaxSize()) {
                val smoothEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
                AnimatedContent(
                    targetState = screen,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        when (resolveScreenTransition(initialState, targetState, navigatingBack)) {
                            ScreenTransitionKind.FADE -> (
                                fadeIn(tween(420, easing = smoothEasing)) +
                                    scaleIn(initialScale = 0.94f, animationSpec = tween(420, easing = smoothEasing))
                                ) togetherWith fadeOut(tween(260))
                            ScreenTransitionKind.TAB_NEXT -> (
                                slideInHorizontally(tween(340, easing = smoothEasing)) { it / 2 } +
                                    fadeIn(tween(320, easing = smoothEasing))
                                ) togetherWith (
                                slideOutHorizontally(tween(300, easing = smoothEasing)) { -it / 3 } +
                                    fadeOut(tween(240))
                                )
                            ScreenTransitionKind.TAB_PREV -> (
                                slideInHorizontally(tween(340, easing = smoothEasing)) { -it / 2 } +
                                    fadeIn(tween(320, easing = smoothEasing))
                                ) togetherWith (
                                slideOutHorizontally(tween(300, easing = smoothEasing)) { it / 3 } +
                                    fadeOut(tween(240))
                                )
                            ScreenTransitionKind.FORWARD -> (
                                slideInHorizontally(tween(340, easing = smoothEasing)) { it * 2 / 3 } +
                                    fadeIn(tween(300, easing = smoothEasing))
                                ) togetherWith (
                                slideOutHorizontally(tween(300, easing = smoothEasing)) { -it / 4 } +
                                    fadeOut(tween(240))
                                )
                            ScreenTransitionKind.BACK -> (
                                slideInHorizontally(tween(340, easing = smoothEasing)) { -it / 2 } +
                                    fadeIn(tween(300, easing = smoothEasing))
                                ) togetherWith (
                                slideOutHorizontally(tween(300, easing = smoothEasing)) { it * 2 / 3 } +
                                    fadeOut(tween(240))
                                )
                        }
                    },
                    label = "screen_transition"
                ) { activeScreen ->
                LaunchedEffect(activeScreen) { navigatingBack = false }
                if (subjects.isEmpty() && activeScreen in listOf(Screen.ADD_TASK_INDIVIDUAL, Screen.ADD_TASK_GROUP, Screen.ADD_SCHEDULE)) {
                    StudioPage("Tambahkan Mata Pelajaran", { back() }) {
                        Text("Buat mata pelajaran terlebih dahulu agar tugas dan jadwal terhubung dengan pelajaran yang benar.")
                        Button(onClick = { navigateTo(Screen.TASKS) }, modifier = Modifier.fillMaxWidth()) { Text("Tambahkan Mata Pelajaran") }
                    }
                } else when (activeScreen) {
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
                        onNavigateToRegister = { screen = Screen.REGISTER },
                        onNavigateToForgotPassword = { message = "Reset password otomatis belum tersedia pada MVP. Hubungi pengelola server untuk bantuan akun." })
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
                    Screen.HOME -> DashboardScreen(tasks = tasks, schedules = schedules,
                        groups = groups.map { it.getString("id") to it.getString("name") },
                        onNavigateToTasks = { navigateTo(Screen.TASKS) }, onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                        onAddNewTask = { openAddTask() },
                        onNavigateToGroupDetail = { id -> if (id.isNotBlank()) openGroup(id) else openGroups() },
                        onLogout = { logout() },
                        showBottomBar = false)
                    Screen.TASKS -> TaskScreen(tasks = tasks, subjectList = subjectNames,
                        groups = groups.map { it.getString("id") to it.getString("name") }, onOpenGroup = { openGroup(it) },
                        onAddSubject = { name, onSaved -> work {
                            repository.request("POST", "/subjects", json("name" to name))
                            onSaved(); refreshAfterSave()
                        } },
                        onOpenTask = { taskId = it; returnFromTask = Screen.TASKS; navigateTo(Screen.TASK_EDIT) },
                        onDeleteSubject = { name -> work { repository.request("DELETE", "/subjects/${subjectId(name)}"); refreshAfterSave() } },
                        onJoinGroupWithCode = { code, onJoined -> join(code, onJoined) }, onNavigateToDashboard = { navigateTo(Screen.HOME) },
                        onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                        onNavigateToSubjectDetail = { subjectName = it; navigateTo(Screen.TASK_DETAIL) },
                        onNavigateToGroupDetail = { openGroups() },
                        onNavigateToAddTaskChoice = { openAddTask() }, onLogout = { logout() },
                        showBottomBar = false)
                    Screen.TASK_DETAIL -> TaskDetailScreen(subjectName = subjectName, tasks = tasks.filter { !it.isGroup },
                        onNavigateBack = { back() }, onNavigateToAddTask = { openAddTask() },
                        onNavigateToDashboard = { navigateTo(Screen.HOME) }, onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                        onToggleTaskComplete = { id -> mutate("PUT", "/tasks/$id", json("status" to if (tasks.first { it.id == id }.completed) "To Do" else "Done")) },
                        onDeleteTask = { mutate("DELETE", "/tasks/$it") },
                        onOpenTask = { taskId = it; returnFromTask = Screen.TASK_DETAIL; navigateTo(Screen.TASK_EDIT) },
                        showBottomBar = false)
                    Screen.TASK_EDIT -> {
                        val task = rawTasks.firstOrNull { it.getString("id") == taskId }
                        if (task == null) StudioPage("Detail Tugas", { back() }) { Text("Tugas tidak tersedia. Muat ulang data atau kembali.") }
                        else ConnectedTaskEditor(task, groups.firstOrNull { it.getString("id") == task.optString("group_id") }, uid, { back() },
                            onSave = { body, uri, name -> work {
                                if (uri != null) body.put("attachment", repository.attachment(uri, name))
                                repository.request("PUT", "/tasks/$taskId", body)
                                refreshAfterSave()
                                back()
                            } },
                            onOpenAttachment = { id -> work {
                                val (file, mime) = repository.downloadAttachment(id)
                                val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
                                val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                context.startActivity(Intent.createChooser(intent, "Buka lampiran"))
                            } },
                            onDelete = { mutate("DELETE", "/tasks/$taskId") { back() } })
                    }
                    Screen.ADD_TASK_CHOICE -> AddTaskChoiceScreen({ back() }, { screen = Screen.ADD_TASK_INDIVIDUAL }, { openGroups() })
                    Screen.ADD_TASK_INDIVIDUAL -> AddIndividualTaskScreen(onNavigateBack = { back() }, availableSubjects = subjectNames,
                        onSaveSuccess = { a,b,c,d,e,f,g,h -> createTask(a,b,c,d,e,f,g,h,false) })
                    Screen.ADD_TASK_GROUP -> AddGroupTaskScreen(onNavigateBack = { back() }, availableSubjects = subjectNames,
                        onNavigateToNext = { a,b,c,d,e,f,g,h -> createTask(a,b,c,d,e,f,g,h,true) })
                    Screen.GROUPS -> GroupHubScreen(groups, { back() }, { screen = Screen.CREATE_GROUP }, { openGroup(it) }, { join(it) }, pendingInvite)
                    Screen.CREATE_GROUP -> CreateGroupScreen(onNavigateBack = { back() },
                        onCreateGroupSuccess = { name, description -> mutate("POST", "/groups", json("name" to name, "description" to description)) {
                            openGroup(it.getString("id")); inviteLink = "jadwalstudio://join/" + it.getString("inviteToken")
                        } })
                    Screen.GROUP_DETAIL -> if (group != null) ConnectedGroupDetail(group, rawTasks.filter { it.optString("group_id") == groupId }, uid,
                        { back() }, { navigateTo(Screen.ADD_TASK_GROUP) },
                        { taskId = it; returnFromTask = Screen.GROUP_DETAIL; navigateTo(Screen.TASK_EDIT) },
                        { navigateTo(Screen.GROUP_MEMBERS) }, { navigateTo(Screen.GROUP_INVITE) }, { navigateTo(Screen.GROUP_LOGS) },
                        { navigateTo(Screen.TRANSFER_OWNERSHIP) },
                        { navigateTo(Screen.HOME) }, { navigateTo(Screen.TASKS, isBack = true) }, { navigateTo(Screen.SCHEDULE) },
                        showBottomBar = false)
                        else StudioPage("Kelompok", { back() }) { Text("Kelompok tidak tersedia atau akses telah dicabut.") }
                    Screen.GROUP_MEMBERS -> if (group != null) ConnectedMembersScreen(
                        group = group, userId = uid, onBack = { back() },
                        onInvite = { screen = Screen.GROUP_INVITE },
                        onTransferOwnership = { screen = Screen.TRANSFER_OWNERSHIP },
                        onRemove = { mutate("DELETE", "/groups/$groupId/members/$it") }
                    ) else StudioPage("Anggota Kelompok", { back() }) { Text("Kelompok tidak tersedia atau akses telah dicabut.") }
                    Screen.GROUP_INVITE -> ConnectedInviteScreen(inviteLink, { back() },
                        { mutate("POST", "/groups/$groupId/invite") { inviteLink = "jadwalstudio://join/" + it.getString("inviteToken") } },
                        { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, inviteLink), "Bagikan undangan")) },
                        { (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Undangan JadwalStudio", inviteLink)); message = "Link disalin." })
                    Screen.TRANSFER_OWNERSHIP -> {
                        val memberList = (group?.items("members") ?: emptyList()).map { m ->
                            val isOwnerRole = m.optString("role").equals("owner", ignoreCase = true) || group?.optString("owner_id") == m.optString("id")
                            TransferMemberItem(
                                userId = m.optString("id"),
                                name = m.optString("name", "Anggota"),
                                role = if (isOwnerRole) "owner" else "member",
                                completedTasks = m.optInt("finished", 6),
                                totalTasks = m.optInt("assigned", 8),
                                contributionPercent = m.optInt("contribution", 75)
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
                        val logs = state.items("logs").filter { it.getString("group_id") == groupId }.mapIndexed { index, row ->
                            GroupLogItem(id = row.getString("id"), groupName = group?.optString("name") ?: "", meetingNumber = "Meeting #${index + 1}",
                                date = row.getString("date"), attendees = row.getString("attendees"), decisions = row.getString("decisions"),
                                actionItems = row.getString("action_items"), nextMeetingDate = row.getString("next_meeting_date"),
                                canDelete = row.optString("created_by") == uid || group?.optString("owner_id") == uid)
                        }
                        GroupLogScreen(
                            groupName = group?.optString("name") ?: "",
                            subjectName = group?.optString("subject_name", "") ?: "",
                            logs = logs,
                            onAddLog = { log, onSaved -> work {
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
                                }
                                onSaved()
                                refreshAfterSave()
                            } },
                            onDeleteLog = { mutate("DELETE", "/logs/$it") },
                            onNavigateBack = { back() },
                            onNavigateToDashboard = { navigateTo(Screen.HOME) },
                            onNavigateToTasks = { navigateTo(Screen.TASKS, isBack = true) },
                            onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                            showBottomBar = false
                        )
                    }
                    Screen.SCHEDULE -> {
                        val deadlineAgendas = tasks.filter { it.due.isNotBlank() }.map { t ->
                            CalendarAgendaItem.TaskDeadline(
                                taskId = t.id,
                                taskTitle = t.title,
                                subjectOrGroup = if (t.isGroup) t.groupName else t.subject,
                                deadlineTime = t.due
                            )
                        }
                        ScheduleScreen(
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
                    Screen.ADD_EVENT -> {
                        AddEventScreen(
                            onNavigateBack = { back() },
                            availableGroups = groups.map { Pair(it.getString("id"), it.getString("name")) },
                            initialDate = selectedCalendarDate.ifBlank { null },
                            onSaveEvent = { newEvent ->
                                calendarEvents.add(newEvent)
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
                }

                val bottomNavTab = when (screen) {
                    Screen.HOME -> BottomNavTab.DASHBOARD
                    Screen.TASKS, Screen.TASK_DETAIL, Screen.GROUP_DETAIL, Screen.GROUP_LOGS -> BottomNavTab.TUGAS
                    Screen.SCHEDULE -> BottomNavTab.JADWAL
                    else -> null
                }
                AnimatedVisibility(
                    visible = bottomNavTab != null,
                    enter = slideInVertically(tween(280, easing = smoothEasing)) { it } + fadeIn(tween(240)),
                    exit = slideOutVertically(tween(220, easing = smoothEasing)) { it } + fadeOut(tween(180)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    val activeTab = bottomNavTab ?: BottomNavTab.DASHBOARD
                    AppBottomNavigationBar(
                        selectedTab = activeTab,
                        onNavigateToDashboard = { if (screen != Screen.HOME) navigateTo(Screen.HOME) },
                        onNavigateToTasks = {
                            when (screen) {
                                Screen.TASKS -> Unit
                                Screen.TASK_DETAIL, Screen.GROUP_DETAIL, Screen.GROUP_LOGS -> navigateTo(Screen.TASKS, isBack = true)
                                else -> navigateTo(Screen.TASKS)
                            }
                        },
                        onNavigateToSchedule = { if (screen != Screen.SCHEDULE) navigateTo(Screen.SCHEDULE) }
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
            onDismiss = { if (!update.isMandatory) availableUpdate = null },
            onUpdate = {
                if (update.apkUrl.isNotBlank()) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(update.apkUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        try {
                            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? android.app.DownloadManager
                            val request = android.app.DownloadManager.Request(android.net.Uri.parse(update.apkUrl)).apply {
                                setTitle("Pembaruan JadwalStudio v${update.versionName}")
                                setDescription("Mengunduh file pembaruan...")
                                setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, "JadwalStudio-${update.versionName}.apk")
                                setMimeType("application/vnd.android.package-archive")
                            }
                            dm?.enqueue(request)
                            message = "Mengunduh pembaruan. Silakan periksa notifikasi."
                        } catch (err: Exception) {
                            message = "Gagal memulai unduhan: ${err.message}"
                        }
                    }
                } else {
                    message = "Tautan file pembaruan belum tersedia."
                }
            }
        )
    }
}
