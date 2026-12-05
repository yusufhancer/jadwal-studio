package com.jadwalstudio.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jadwalstudio.app.BuildConfig
import com.jadwalstudio.app.notifications.BackgroundSyncService
import com.jadwalstudio.app.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

fun JSONObject.items(key: String): List<JSONObject> = optJSONArray(key)?.let { array ->
    (0 until array.length()).map { array.getJSONObject(it) }
} ?: emptyList()

fun JSONObject.strings(key: String): List<String> = optJSONArray(key)?.let { array ->
    (0 until array.length()).map { array.getString(it) }
} ?: emptyList()

fun json(vararg values: Pair<String, Any?>) = JSONObject().apply {
    values.forEach { (key, value) -> put(key, when (value) {
        null -> JSONObject.NULL
        is List<*> -> JSONArray(value)
        else -> value
    }) }
}

class ApiException(message: String, val code: Int = 0) : Exception(message)

data class AppUpdate(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
    val isMandatory: Boolean
)

data class TaskHistoryEntry(
    val id: String,
    val title: String,
    val dateLabel: String
)

data class SchoolIdentityResult(
    val identityNumber: String,
    val rawIdentity: String,
    val role: String,
    val fullName: String,
    val classOrSubject: String,
    val gender: String = ""
)

/** Server is the source of truth. Encrypted cache is read-only when disconnected. */
class StudioRepository(private val context: Context) {
    private val sessionLock = Mutex()
    private val refreshLock = Mutex()
    private val tokenRefreshLock = Mutex()
    private val preferences = context.getSharedPreferences("studio_session", Context.MODE_PRIVATE)
    private val cache = AtomicFile(File(context.noBackupFilesDir, "studio-cache.enc"))
    private val vault = Vault()
    var baseUrl: String = preferences.getString("server", BuildConfig.API_BASE_URL)
        ?.takeIf { it.startsWith("https://") }?.trimEnd('/') ?: BuildConfig.API_BASE_URL.trimEnd('/')
        private set
    private var token: String = runCatching {
        preferences.getString("session", null)?.let { vault.decrypt(it) } ?: ""
    }.getOrDefault("")
    private var refreshToken: String = runCatching {
        preferences.getString("refresh_session", null)?.let { vault.decrypt(it) } ?: ""
    }.getOrDefault("")
    var signedIn by mutableStateOf(token.isNotBlank())
        private set
    var hasSeenOnboarding by mutableStateOf(preferences.getBoolean("onboarding_seen", false))
        private set
    var state by mutableStateOf(if (signedIn) runCatching {
        JSONObject(vault.decrypt(cache.readFully().toString(Charsets.UTF_8)))
    }.getOrDefault(JSONObject()) else JSONObject())
        private set
    var offline by mutableStateOf(false)
        private set

    fun markOnboardingSeen() {
        if (!hasSeenOnboarding) {
            hasSeenOnboarding = true
            preferences.edit().putBoolean("onboarding_seen", true).apply()
        }
    }

    fun setServer(value: String) {
        val parsed = runCatching { URL(value.trim()) }.getOrNull()
        require(parsed != null && parsed.host.isNotBlank() && parsed.userInfo == null && parsed.query == null && parsed.ref == null &&
            (parsed.protocol == "https" || (BuildConfig.DEBUG && parsed.protocol == "http"))) {
            "Masukkan alamat HTTPS yang valid (HTTP hanya untuk build debug lokal)."
        }
        require(!signedIn) { "Keluar dari akun sebelum mengganti server." }
        baseUrl = value.trim().trimEnd('/')
        preferences.edit().putString("server", baseUrl).apply()
        cache.delete()
    }

    fun installedVersionCode(): Long = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(BuildConfig.VERSION_CODE.toLong())

    fun installedVersionName(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME

    suspend fun checkForUpdate(): AppUpdate? = withContext(Dispatchers.IO) {
        val endpoint = "${BuildConfig.SUPABASE_URL}/rest/v1/app_versions?select=*&order=version_code.desc&limit=1"
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 12000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)

            val status = connection.responseCode
            if (status in 200..299) {
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val array = JSONArray(text)
                if (array.length() > 0) {
                    val item = array.getJSONObject(0)
                    val remoteCode = item.optInt("version_code", 0)
                    if (remoteCode.toLong() > installedVersionCode()) {
                        return@withContext AppUpdate(
                            versionCode = remoteCode,
                            versionName = item.optString("version_name", "Terbaru"),
                            apkUrl = item.optString("apk_url", ""),
                            changelog = item.optString("changelog", "Pembaruan versi terbaru telah tersedia."),
                            isMandatory = item.optBoolean("is_mandatory", false)
                        )
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        confirmation: String,
        role: String = "student",
        identityNumber: String = "",
        className: String = ""
    ) {
        request(
            "POST",
            "/auth/register",
            json(
                "name" to name,
                "email" to email,
                "password" to password,
                "confirmPassword" to confirmation,
                "role" to role,
                "identityNumber" to identityNumber,
                "className" to className
            )
        )
    }

    suspend fun lookupSchoolIdentity(identity: String): SchoolIdentityResult? = withContext(Dispatchers.IO) {
        val clean = identity.filter { it.isDigit() }
        if (clean.isBlank()) return@withContext null
        val conn = URL("$baseUrl/rest/v1/rpc/lookup_school_identity").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
            conn.doOutput = true
            val bytes = json("p_identity" to clean).toString().toByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            if (conn.responseCode !in 200..299) return@withContext null
            val raw = conn.inputStream.bufferedReader().use { it.readText() }.trim()
            if (raw.isBlank() || raw == "null") return@withContext null
            val obj = JSONObject(raw)
            if (obj.optString("full_name").isBlank()) return@withContext null
            SchoolIdentityResult(
                identityNumber = obj.optString("identity_number", clean),
                rawIdentity = obj.optString("raw_identity", clean),
                role = obj.optString("role", "student"),
                fullName = obj.optString("full_name"),
                classOrSubject = obj.optString("class_or_subject"),
                gender = obj.optString("gender")
            )
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    suspend fun resolveLoginEmail(identifier: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val trimmed = identifier.trim()
        require(trimmed.isNotBlank()) { "Masukkan NIS, NIP, atau Email." }
        if (trimmed.contains("@")) return@withContext trimmed to ""
        val conn = URL("$baseUrl/rest/v1/rpc/resolve_login_email").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
            conn.doOutput = true
            val bytes = json("p_identifier" to trimmed).toString().toByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = obj.optString("message", obj.optString("msg", "NIS / NIP belum terdaftar."))
                throw ApiException(msg, code)
            }
            val resolvedEmail = obj.optString("email")
            require(resolvedEmail.isNotBlank()) { "NIS / NIP belum terdaftar." }
            resolvedEmail to obj.optString("role", "student")
        } finally {
            conn.disconnect()
        }
    }

    suspend fun updatePhoto(uri: android.net.Uri) = withContext(Dispatchers.IO) {
        val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth > 0 && options.outHeight > 0) { "Foto tidak dapat dibaca. Pilih JPG atau PNG." }
        options.inJustDecodeBounds = false
        options.inSampleSize = com.jadwalstudio.app.utils.photoSampleSize(options.outWidth, options.outHeight)
        val bitmap = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalArgumentException("Foto tidak dapat dibaca.")
        val bytes = java.io.ByteArrayOutputStream().use { output ->
            try {
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, output)) { "Foto gagal diproses. Pilih foto lain." }
                output.toByteArray()
            }
            finally { bitmap.recycle() }
        }
        require(bytes.size <= 512000) { "Foto terlalu besar. Pilih foto lain." }
        request("PUT", "/profile/photo", json("photo" to Base64.encodeToString(bytes, Base64.NO_WRAP)))
    }

    suspend fun login(identifier: String, password: String, remember: Boolean): String {
        val (resolvedEmail, resolvedRole) = if (baseUrl.contains("supabase.co")) {
            resolveLoginEmail(identifier)
        } else {
            identifier.trim() to ""
        }
        val result = request("POST", "/auth/login", json("email" to resolvedEmail, "password" to password))
        val userObj = result.getJSONObject("user")
        val finalRole = userObj.optString("role").ifBlank { resolvedRole.ifBlank { "student" } }
        userObj.put("role", finalRole)
        sessionLock.withLock {
            cache.delete()
            token = result.getString("token")
            refreshToken = result.optString("refresh_token", "")
            state = json("user" to userObj)
            signedIn = true
            hasSeenOnboarding = true
            preferences.edit().apply {
                putBoolean("onboarding_seen", true)
                if (remember) {
                    putString("session", vault.encrypt(token))
                    if (refreshToken.isNotBlank()) {
                        putString("refresh_session", vault.encrypt(refreshToken))
                    } else {
                        remove("refresh_session")
                    }
                } else {
                    remove("session")
                    remove("refresh_session")
                }
            }.apply()
        }
        return finalRole
    }

    suspend fun logout() {
        if (baseUrl.contains("supabase.co")) {
            try {
                if (token.isNotBlank()) {
                    request("POST", "/auth/logout")
                }
            } catch (_: Exception) {
                // Expired/revoked JWT or offline must never block logging out locally.
            } finally {
                clearSession()
            }
        } else {
            try {
                request("POST", "/auth/logout")
            } catch (error: ApiException) {
                if (error.code !in listOf(401, 403)) throw error
            }
            clearSession()
        }
    }

    suspend fun clearSession() = sessionLock.withLock {
        token = ""
        refreshToken = ""
        signedIn = false
        state = JSONObject()
        preferences.edit().remove("session").remove("refresh_session").apply()
        ReminderScheduler.cancelBackgroundSync(context)
        BackgroundSyncService.stop(context)
        cache.delete()
        withContext(Dispatchers.IO) {
            File(context.cacheDir, "attachments").deleteRecursively()
            File(context.cacheDir, "classroom_downloads").deleteRecursively()
            File(context.filesDir, "task_attachments").deleteRecursively()
            File(context.filesDir, "task_history").deleteRecursively()
        }
        Unit
    }

    private fun isJwtExpiringSoon(jwt: String, leewaySeconds: Long = 90L): Boolean {
        if (jwt.isBlank()) return false
        return try {
            val parts = jwt.split(".")
            if (parts.size < 2) return false
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
            val exp = JSONObject(payload).optLong("exp", 0L)
            if (exp <= 0L) false else (System.currentTimeMillis() / 1000L) + leewaySeconds >= exp
        } catch (_: Exception) {
            false
        }
    }

    private fun isExpiredTokenError(status: Int, rawText: String): Boolean {
        if (status == 401) return true
        return status == 403 && (
            rawText.contains("bad_jwt", ignoreCase = true) ||
                rawText.contains("token is expired", ignoreCase = true) ||
                rawText.contains("invalid claims", ignoreCase = true) ||
                rawText.contains("JWT expired", ignoreCase = true)
            )
    }

    private suspend fun tryRefreshSession(): Boolean = tokenRefreshLock.withLock {
        if (!baseUrl.contains("supabase.co") || refreshToken.isBlank()) return@withLock false
        if (token.isNotBlank() && !isJwtExpiringSoon(token, 30L)) return@withLock true
        withContext(Dispatchers.IO) {
            val conn = URL("$baseUrl/auth/v1/token?grant_type=refresh_token").openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 10000
                conn.readTimeout = 15000
                conn.setRequestProperty("Accept", "application/json")
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                conn.doOutput = true
                val bytes = json("refresh_token" to refreshToken).toString().toByteArray()
                conn.setFixedLengthStreamingMode(bytes.size)
                conn.outputStream.use { it.write(bytes) }
                if (conn.responseCode !in 200..299) return@withContext false
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext false
                val newToken = obj.optString("access_token")
                val newRefresh = obj.optString("refresh_token")
                if (newToken.isBlank()) return@withContext false
                token = newToken
                if (newRefresh.isNotBlank()) refreshToken = newRefresh
                if (preferences.contains("session")) {
                    preferences.edit().apply {
                        putString("session", vault.encrypt(token))
                        if (refreshToken.isNotBlank()) putString("refresh_session", vault.encrypt(refreshToken))
                    }.apply()
                }
                true
            } catch (_: Exception) {
                false
            } finally {
                conn.disconnect()
            }
        }
    }

    private suspend fun ensureValidSupabaseToken() {
        if (baseUrl.contains("supabase.co") && token.isNotBlank() && isJwtExpiringSoon(token, 90L)) {
            tryRefreshSession()
        }
    }

    fun hasNotifiedWarning(warningId: String): Boolean {
        if (warningId.isBlank()) return true
        val set = preferences.getStringSet("notified_warnings", emptySet()) ?: emptySet()
        return warningId in set
    }

    fun markWarningNotified(warningId: String) {
        if (warningId.isBlank()) return
        val existing = (preferences.getStringSet("notified_warnings", emptySet()) ?: emptySet()).toMutableSet()
        if (existing.add(warningId)) {
            preferences.edit().putStringSet("notified_warnings", HashSet(existing)).apply()
        }
    }

    /** Fires brutal-vibrating local notifications for newly arrived warnings and teacher classroom tasks. */
    fun notifyIncomingAlerts() {
        synchronized(notificationLock) {
            if (!signedIn) return
            val snapshot = state
            val userObj = snapshot.optJSONObject("user") ?: return
            val uid = userObj.optString("id")
            if (uid.isBlank()) return
            val role = userObj.optString("role", "student")

            snapshot.items("warnings").forEach { w ->
                val wid = w.optString("id")
                val targetUid = w.optString("target_user_id")
                val readAt = w.optString("read_at")
                if (wid.isNotBlank() && targetUid == uid && readAt.isBlank() && !hasNotifiedWarning(wid)) {
                    val posted = ReminderScheduler.postWarningNotification(
                        context = context,
                        warningId = wid,
                        taskTitle = w.optString("task_title", "Tugas Kelompok"),
                        senderName = w.optString("sender_name", "Ketua Kelompok"),
                        message = w.optString("message"),
                        taskId = w.optString("task_id")
                    )
                    if (posted) markWarningNotified(wid)
                }
            }

            val nowMs = System.currentTimeMillis()
            val recentWindowMs = 15 * 60_000L

            fun processTaskStream(
                seenKey: String,
                initKey: String,
                timestampField: String = "created_at",
                entries: List<Triple<String, JSONObject, () -> Boolean>>
            ) {
                val initialized = preferences.getBoolean(initKey, false)
                val seen = (preferences.getStringSet(seenKey, emptySet()) ?: emptySet()).toMutableSet()
                var changed = false
                entries.forEach { (eventId, obj, postAlert) ->
                    if (eventId.isBlank() || eventId in seen) return@forEach
                    val tsRaw = obj.optString(timestampField).ifBlank { obj.optString("updated_at").ifBlank { obj.optString("created_at") } }
                    val eventMs = ReminderScheduler.parseServerTimestampMillis(tsRaw)
                    val isRecent = eventMs != null && (nowMs - eventMs) in 0L..recentWindowMs
                    if (initialized || isRecent) {
                        if (postAlert()) {
                            seen.add(eventId)
                            changed = true
                        }
                    } else {
                        // Seed older pre-existing tasks/reviews silently on first launch after update.
                        seen.add(eventId)
                        changed = true
                    }
                }
                if (changed || !initialized) {
                    preferences.edit()
                        .putStringSet(seenKey, HashSet(seen))
                        .putBoolean(initKey, true)
                        .apply()
                }
            }

            val groupById = snapshot.items("groups").associateBy { it.optString("id") }
            val groupNameById = groupById.mapValues { it.value.optString("name", "Kelompok") }
            val groupEntries = snapshot.items("tasks").mapNotNull { t ->
                val gid = t.optString("group_id").takeUnless { it.isEmpty() || it == "null" } ?: return@mapNotNull null
                val tid = t.optString("id")
                if (tid.isBlank() || t.optString("created_by") == uid) return@mapNotNull null
                val assignees = t.strings("assigneeIds")
                if (assignees.isNotEmpty() && uid !in assignees) return@mapNotNull null
                val groupName = groupNameById[gid] ?: "Kelompok"
                Triple(tid, t) {
                    ReminderScheduler.postNewGroupTaskNotification(
                        context = context,
                        taskId = tid,
                        groupName = groupName,
                        taskTitle = t.optString("title", "Tugas Kelompok"),
                        deadline = t.optString("deadline")
                    )
                }
            }
            processTaskStream(
                seenKey = "notified_group_tasks_$uid",
                initKey = "group_notif_initialized_$uid",
                entries = groupEntries
            )

            // Ketua menerima notifikasi saat tugas kelompok mencapai 100% (Pending).
            val pendingReviewEntries = snapshot.items("tasks").mapNotNull { t ->
                val gid = t.optString("group_id").takeUnless { it.isEmpty() || it == "null" } ?: return@mapNotNull null
                val grp = groupById[gid] ?: return@mapNotNull null
                if (grp.optString("owner_id") != uid) return@mapNotNull null
                if (!t.optString("approval_status").equals("pending", ignoreCase = true)) return@mapNotNull null
                val tid = t.optString("id")
                val submittedBy = t.optString("submitted_by")
                if (tid.isBlank() || submittedBy == uid) return@mapNotNull null
                val stamp = t.optString("submitted_at").ifBlank { t.optString("updated_at") }
                val eventKey = "${tid}_pending_$stamp"
                Triple(eventKey, t) {
                    ReminderScheduler.postGroupTaskSubmittedNotification(
                        context = context,
                        taskId = tid,
                        groupName = grp.optString("name", "Kelompok"),
                        submitterName = t.optString("submitted_by_name", "Anggota"),
                        taskTitle = t.optString("title", "Tugas Kelompok")
                    )
                }
            }
            processTaskStream(
                seenKey = "notified_group_pending_$uid",
                initKey = "group_pending_initialized_$uid",
                timestampField = "submitted_at",
                entries = pendingReviewEntries
            )

            // Anggota yang ditugaskan menerima notifikasi saat Ketua Accept atau Deny tugas.
            val memberReviewEntries = snapshot.items("tasks").mapNotNull { t ->
                val gid = t.optString("group_id").takeUnless { it.isEmpty() || it == "null" } ?: return@mapNotNull null
                val grp = groupById[gid] ?: return@mapNotNull null
                if (grp.optString("owner_id") == uid) return@mapNotNull null
                val approval = t.optString("approval_status").lowercase()
                if (approval != "approved" && approval != "rejected") return@mapNotNull null
                val tid = t.optString("id")
                val assignees = t.strings("assigneeIds")
                val submittedBy = t.optString("submitted_by")
                if (tid.isBlank() || (uid !in assignees && submittedBy != uid)) return@mapNotNull null
                val stamp = t.optString("reviewed_at").ifBlank { t.optString("updated_at") }
                val eventKey = "${tid}_${approval}_$stamp"
                Triple(eventKey, t) {
                    ReminderScheduler.postGroupTaskReviewedNotification(
                        context = context,
                        taskId = tid,
                        groupName = grp.optString("name", "Kelompok"),
                        taskTitle = t.optString("title", "Tugas Kelompok"),
                        approved = approval == "approved",
                        leaderNote = t.optString("leader_note")
                    )
                }
            }
            processTaskStream(
                seenKey = "notified_group_reviews_$uid",
                initKey = "group_review_initialized_$uid",
                timestampField = "reviewed_at",
                entries = memberReviewEntries
            )

            if (role.equals("teacher", ignoreCase = true)) return

            val classroomEntries = snapshot.items("classrooms")
                .filter { it.optString("teacher_id") != uid }
                .flatMap { cls ->
                    val clsName = cls.optString("name", "Kelas")
                    val teacherName = cls.optString("teacher_name", "Guru")
                    cls.items("tasks")
                        .filter { it.optString("created_by") != uid }
                        .map { ct ->
                            val taskId = ct.optString("id")
                            Triple(taskId, ct) {
                                ReminderScheduler.postNewClassroomTaskNotification(
                                    context = context,
                                    classroomTaskId = taskId,
                                    classroomName = clsName,
                                    teacherName = teacherName,
                                    taskTitle = ct.optString("title", "Tugas Baru"),
                                    deadline = ct.optString("deadline")
                                )
                            }
                        }
                }
            processTaskStream(
                seenKey = "notified_classroom_tasks_$uid",
                initKey = "classroom_notif_initialized_$uid",
                entries = classroomEntries
            )
        }
    }

    companion object {
        private val notificationLock = Any()
    }

    private fun attachmentsDir(): File = File(context.filesDir, "task_attachments").apply { mkdirs() }
    private fun attachmentMetaFile(): File = File(attachmentsDir(), "meta.json")

    private fun readAttachmentMeta(): JSONObject = runCatching {
        val file = attachmentMetaFile()
        if (file.exists()) JSONObject(file.readText()) else JSONObject()
    }.getOrDefault(JSONObject())

    private fun mimeForExt(ext: String): String = when (ext.lowercase()) {
        "pdf" -> "application/pdf"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        else -> "application/octet-stream"
    }

    private data class PersistedAttachment(
        val id: String,
        val name: String,
        val ext: String,
        val mime: String,
        val bytes: ByteArray
    )

    private fun persistTaskAttachment(taskId: String, attachment: JSONObject?) {
        if (taskId.isBlank() || attachment == null) return
        persistTaskAttachments(taskId, listOf(attachment))
    }

    private fun persistTaskAttachments(taskId: String, attachments: List<JSONObject>): List<PersistedAttachment> {
        if (taskId.isBlank() || attachments.isEmpty()) return emptyList()
        val persisted = mutableListOf<PersistedAttachment>()
        runCatching {
            val meta = readAttachmentMeta()
            val listKey = "${taskId}__list"
            val existing = meta.optJSONArray(listKey) ?: JSONArray()
            for (attachment in attachments) {
                val name = attachment.optString("name")
                val content = attachment.optString("content")
                if (name.isBlank() || content.isBlank()) continue
                val attId = attachment.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
                val ext = name.substringAfterLast('.', "bin").lowercase()
                val mime = mimeForExt(ext)
                val bytes = Base64.decode(content, Base64.DEFAULT)
                val target = File(attachmentsDir(), "${taskId}_${attId}.$ext")
                target.writeBytes(bytes)
                existing.put(
                    json(
                        "id" to attId,
                        "taskId" to taskId,
                        "name" to name,
                        "size" to bytes.size.toLong(),
                        "mime" to mime,
                        "fileUri" to android.net.Uri.fromFile(target).toString(),
                        "path" to target.absolutePath
                    )
                )
                persisted += PersistedAttachment(
                    id = attId,
                    name = name,
                    ext = ext,
                    mime = mime,
                    bytes = bytes
                )
            }
            if (existing.length() > 0) {
                meta.put(listKey, existing)
                meta.put(taskId, existing.getJSONObject(0))
                attachmentMetaFile().writeText(meta.toString())
            }
        }
        return persisted
    }

    private suspend fun uploadTaskAttachmentsToSupabase(taskId: String, items: List<PersistedAttachment>) {
        ensureValidSupabaseToken()
        val uid = currentUid()
        require(uid.isNotBlank() && token.isNotBlank()) { "Akun tidak valid untuk mengunggah lampiran." }
        for (item in items) {
            val safeName = item.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file.${item.ext}" }
            val storagePath = "$taskId/${item.id}_$safeName"
            val uploadConn = URL("$baseUrl/storage/v1/object/attachments/$storagePath").openConnection() as HttpURLConnection
            try {
                uploadConn.requestMethod = "POST"
                uploadConn.connectTimeout = 20000
                uploadConn.readTimeout = 60000
                uploadConn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                uploadConn.setRequestProperty("Authorization", "Bearer $token")
                uploadConn.setRequestProperty("Content-Type", item.mime)
                uploadConn.setRequestProperty("x-upsert", "true")
                uploadConn.doOutput = true
                uploadConn.setFixedLengthStreamingMode(item.bytes.size)
                uploadConn.outputStream.use { it.write(item.bytes) }
                val upStatus = uploadConn.responseCode
                if (upStatus !in 200..299) {
                    val err = uploadConn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val msg = runCatching { JSONObject(err).optString("message") }.getOrDefault("")
                        .ifBlank { "Gagal mengunggah lampiran ($upStatus)." }
                    throw ApiException(msg, upStatus)
                }
            } finally {
                uploadConn.disconnect()
            }

            val rowConn = URL("$baseUrl/rest/v1/attachments").openConnection() as HttpURLConnection
            try {
                rowConn.requestMethod = "POST"
                rowConn.connectTimeout = 15000
                rowConn.readTimeout = 20000
                rowConn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                rowConn.setRequestProperty("Authorization", "Bearer $token")
                rowConn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                rowConn.setRequestProperty("Prefer", "return=minimal")
                rowConn.doOutput = true
                val rowBytes = json(
                    "id" to item.id,
                    "task_id" to taskId,
                    "name" to item.name,
                    "mime" to item.mime,
                    "size" to item.bytes.size,
                    "storage_path" to storagePath,
                    "uploaded_by" to uid
                ).toString().toByteArray()
                rowConn.setFixedLengthStreamingMode(rowBytes.size)
                rowConn.outputStream.use { it.write(rowBytes) }
                val rowStatus = rowConn.responseCode
                if (rowStatus !in 200..299) {
                    val err = rowConn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val msg = runCatching { JSONObject(err).optString("message") }.getOrDefault("")
                        .ifBlank { "Gagal menyimpan metadata lampiran ($rowStatus)." }
                    throw ApiException(msg, rowStatus)
                }
            } finally {
                rowConn.disconnect()
            }
        }
    }

    suspend fun deleteServerAttachment(attachmentId: String, storagePath: String = "") = withContext(Dispatchers.IO) {
        require(attachmentId.isNotBlank()) { "ID lampiran tidak valid." }
        request("DELETE", "/rest/v1/attachments?id=eq.$attachmentId")
        if (storagePath.isNotBlank() && baseUrl.contains("supabase.co") && token.isNotBlank()) {
            runCatching {
                val conn = URL("$baseUrl/storage/v1/object/attachments/$storagePath").openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = "DELETE"
                    conn.connectTimeout = 10000
                    conn.readTimeout = 15000
                    conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                    conn.setRequestProperty("Authorization", "Bearer $token")
                    conn.responseCode
                } finally {
                    conn.disconnect()
                }
            }
        }
        Unit
    }

    private fun historyDir(): File = File(context.filesDir, "task_history").apply { mkdirs() }
    private fun historyFile(): File = File(historyDir(), "history.json")

    private fun readHistoryMeta(): JSONObject = runCatching {
        val file = historyFile()
        if (file.exists()) JSONObject(file.readText()) else JSONObject()
    }.getOrDefault(JSONObject())

    private fun formatCreatedDateLabel(createdAt: String): String {
        val idLocale = java.util.Locale("id", "ID")
        val outFmt = java.text.SimpleDateFormat("dd MMM yyyy", idLocale)
        if (createdAt.isNotBlank()) {
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
            )
            for (p in patterns) {
                val parsed = runCatching {
                    java.text.SimpleDateFormat(p, java.util.Locale.US).parse(createdAt.trim())
                }.getOrNull()
                if (parsed != null) return outFmt.format(parsed)
            }
        }
        return outFmt.format(java.util.Date())
    }

    fun taskHistory(taskId: String, createdAt: String = ""): List<TaskHistoryEntry> {
        if (taskId.isBlank()) return emptyList()
        val meta = readHistoryMeta()
        val array = meta.optJSONArray(taskId)
        val entries = mutableListOf<TaskHistoryEntry>()
        if (array != null) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val title = obj.optString("title")
                val dateLabel = obj.optString("dateLabel")
                if (id.isNotBlank() && title.isNotBlank()) {
                    entries += TaskHistoryEntry(id = id, title = title, dateLabel = dateLabel)
                }
            }
        }
        if (entries.none { it.id == "origin" }) {
            entries += TaskHistoryEntry(
                id = "origin",
                title = "Tugas dibuat",
                dateLabel = formatCreatedDateLabel(createdAt)
            )
        }
        return entries
    }

    fun addTaskHistory(taskId: String, title: String, dateLabel: String) {
        if (taskId.isBlank() || title.isBlank()) return
        runCatching {
            val meta = readHistoryMeta()
            val existing = meta.optJSONArray(taskId) ?: JSONArray()
            val updated = JSONArray()
            updated.put(
                json(
                    "id" to java.util.UUID.randomUUID().toString(),
                    "title" to title.trim(),
                    "dateLabel" to dateLabel.trim()
                )
            )
            for (i in 0 until existing.length()) {
                existing.optJSONObject(i)?.let { updated.put(it) }
            }
            meta.put(taskId, updated)
            historyFile().writeText(meta.toString())
        }
    }

    fun removeTaskHistory(taskId: String, entryId: String) {
        if (taskId.isBlank() || entryId.isBlank() || entryId == "origin") return
        runCatching {
            val meta = readHistoryMeta()
            val existing = meta.optJSONArray(taskId) ?: return@runCatching
            val kept = JSONArray()
            for (i in 0 until existing.length()) {
                val obj = existing.optJSONObject(i) ?: continue
                if (obj.optString("id") != entryId) kept.put(obj)
            }
            meta.put(taskId, kept)
            historyFile().writeText(meta.toString())
        }
    }

    fun localAttachments(taskId: String): List<JSONObject> {
        if (taskId.isBlank()) return emptyList()
        val meta = readAttachmentMeta()
        val array = meta.optJSONArray("${taskId}__list")
        if (array != null && array.length() > 0) {
            return (0 until array.length()).mapNotNull { i ->
                val entry = array.optJSONObject(i) ?: return@mapNotNull null
                val path = entry.optString("path")
                if (path.isNotBlank() && File(path).exists()) entry else null
            }
        }
        return listOfNotNull(localAttachmentInfo(taskId))
    }

    fun removeLocalAttachment(taskId: String, attachmentId: String) {
        if (taskId.isBlank() || attachmentId.isBlank()) return
        runCatching {
            val meta = readAttachmentMeta()
            val listKey = "${taskId}__list"
            val array = meta.optJSONArray(listKey)
            if (array != null) {
                val kept = JSONArray()
                for (i in 0 until array.length()) {
                    val entry = array.optJSONObject(i) ?: continue
                    if (entry.optString("id") == attachmentId) {
                        val p = entry.optString("path")
                        if (p.isNotBlank()) File(p).delete()
                    } else {
                        kept.put(entry)
                    }
                }
                meta.put(listKey, kept)
                if (kept.length() > 0) meta.put(taskId, kept.getJSONObject(0)) else meta.remove(taskId)
                attachmentMetaFile().writeText(meta.toString())
            } else {
                val legacy = meta.optJSONObject(taskId)
                if (legacy != null && (legacy.optString("id") == attachmentId || attachmentId == taskId)) {
                    val p = legacy.optString("path")
                    if (p.isNotBlank()) File(p).delete()
                    meta.remove(taskId)
                    attachmentMetaFile().writeText(meta.toString())
                }
            }
        }
    }

    fun localAttachmentInfo(taskId: String): JSONObject? {
        if (taskId.isBlank()) return null
        val entry = readAttachmentMeta().optJSONObject(taskId) ?: return null
        val path = entry.optString("path")
        if (path.isNotBlank() && !File(path).exists()) return null
        return entry
    }

    fun localAttachmentFile(taskId: String): Pair<File, String>? {
        val info = localAttachmentInfo(taskId) ?: return null
        val file = File(info.optString("path"))
        if (!file.exists()) return null
        return file to info.optString("mime", "application/octet-stream")
    }

    fun localAttachmentFileById(taskId: String, attachmentId: String): Pair<File, String>? {
        val list = if (taskId.isNotBlank()) localAttachments(taskId) else emptyList()
        val hit = list.firstOrNull { it.optString("id") == attachmentId }
            ?: run {
                val meta = readAttachmentMeta()
                meta.keys().asSequence()
                    .filter { it.endsWith("__list") }
                    .mapNotNull { meta.optJSONArray(it) }
                    .flatMap { arr -> (0 until arr.length()).asSequence().mapNotNull { arr.optJSONObject(it) } }
                    .firstOrNull { it.optString("id") == attachmentId }
            }
        if (hit != null) {
            val file = File(hit.optString("path"))
            if (file.exists()) return file to hit.optString("mime", "application/octet-stream")
        }
        return if (taskId.isNotBlank()) localAttachmentFile(taskId) else localAttachmentFile(attachmentId)
    }

    fun loadCalendarEventsJson(): String = preferences.getString("calendar_events", "") ?: ""

    fun saveCalendarEventsJson(rawJson: String) {
        preferences.edit().putString("calendar_events", rawJson).apply()
    }

    suspend fun refresh() = refreshLock.withLock refresh@{
        val requestedUid = currentUid()
        try {
            val result = request("GET", "/state")
            sessionLock.withLock {
                if (!signedIn || (requestedUid.isNotBlank() && currentUid() != requestedUid)) return@refresh
                val newJson = result.toString()
                if (newJson != state.toString()) {
                    withContext(Dispatchers.IO) {
                        val bytes = vault.encrypt(newJson).toByteArray()
                        val output = cache.startWrite()
                        try { output.write(bytes); cache.finishWrite(output) }
                        catch (error: Exception) { cache.failWrite(output); throw error }
                    }
                    state = result
                }
                offline = false
            }
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            if (!signedIn) return@refresh
            offline = true
            if (error is ApiException && error.code == 401) clearSession()
            throw error
        }
    }

    suspend fun refreshQuietly(): Boolean {
        if (!signedIn || refreshLock.isLocked) return false
        return refreshLock.withLock refreshQuiet@{
            if (!signedIn) return@refreshQuiet false
            val requestedUid = currentUid()
            try {
                val result = request("GET", "/state")
                sessionLock.withLock {
                    if (!signedIn || (requestedUid.isNotBlank() && currentUid() != requestedUid)) {
                        return@refreshQuiet false
                    }
                    val newJson = result.toString()
                    if (newJson != state.toString()) {
                        withContext(Dispatchers.IO) {
                            val bytes = vault.encrypt(newJson).toByteArray()
                            val output = cache.startWrite()
                            try { output.write(bytes); cache.finishWrite(output) }
                            catch (error: Exception) { cache.failWrite(output); throw error }
                        }
                        state = result
                    }
                    offline = false
                }
                true
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (error is ApiException && error.code == 401) {
                    clearSession()
                } else {
                    offline = true
                }
                false
            }
        }
    }

    private fun currentUid(): String {
        val stateUid = state.optJSONObject("user")?.optString("id").orEmpty()
        if (stateUid.isNotBlank()) return stateUid
        if (token.isBlank()) return ""
        return try {
            val parts = token.split(".")
            if (parts.size < 2) return ""
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
            JSONObject(payload).optString("sub")
        } catch (_: Exception) {
            ""
        }
    }

    private fun generateInviteCode(): String =
        java.util.UUID.randomUUID().toString().replace("-", "").take(8).uppercase()

    private fun extractParam(raw: String, key: String): String {
        val pattern = Regex("(?:^|[?#&])$key=([^&#\\s]+)")
        val encoded = pattern.find(raw)?.groupValues?.getOrNull(1) ?: return ""
        return runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)
    }

    suspend fun verifyRecoveryInput(email: String, input: String): String = withContext(Dispatchers.IO) {
        val trimmed = input.trim()
        require(trimmed.isNotBlank()) { "Masukkan kode OTP atau tempel URL reset dari browser/Gmail." }

        val directToken = extractParam(trimmed, "access_token")
        if (directToken.isNotBlank()) return@withContext directToken

        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            val conn = URL(trimmed).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "GET"
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                val code = conn.responseCode
                val location = conn.getHeaderField("Location").orEmpty()
                val errDesc = extractParam(location, "error_description").ifBlank { extractParam(location, "error") }
                if (errDesc.isNotBlank()) throw ApiException(errDesc, code)
                val locToken = extractParam(location, "access_token")
                if (locToken.isNotBlank()) return@withContext locToken
                if (trimmed.contains("supabase.co")) {
                    throw ApiException("Tautan gagal diverifikasi ($code). Coba minta email reset ulang.", code)
                }
            } finally {
                conn.disconnect()
            }
        }

        val tokenHash = extractParam(trimmed, "token_hash")
        if (tokenHash.isBlank()) {
            require(email.isNotBlank()) { "Email tidak ditemukan. Ulangi dari halaman Lupa Password." }
        }
        for (otpType in if (tokenHash.isNotBlank()) listOf("recovery") else listOf("recovery", "email")) {
            val verifyBody = if (tokenHash.isNotBlank()) {
                json("token_hash" to tokenHash, "type" to otpType)
            } else {
                json("email" to email, "token" to trimmed, "type" to otpType)
            }
            val conn = URL("$baseUrl/auth/v1/verify").openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 15000
                conn.readTimeout = 20000
                conn.setRequestProperty("Accept", "application/json")
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                conn.doOutput = true
                val bytes = verifyBody.toString().toByteArray()
                conn.setFixedLengthStreamingMode(bytes.size)
                conn.outputStream.use { it.write(bytes) }
                val status = conn.responseCode
                val stream = if (status in 200..299) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (status in 200..299) {
                    val accessToken = obj.optString("access_token")
                    if (accessToken.isNotBlank()) return@withContext accessToken
                }
                if (otpType == "email" || tokenHash.isNotBlank()) {
                    throw ApiException(
                        obj.optString("msg", obj.optString("error_description", "Kode OTP tidak valid atau sudah kadaluarsa ($status).")),
                        status
                    )
                }
            } finally {
                conn.disconnect()
            }
        }
        throw ApiException("Kode OTP tidak valid atau sudah kadaluarsa.", 400)
    }

    suspend fun completePasswordReset(recoveryToken: String, newPassword: String) = withContext(Dispatchers.IO) {
        require(recoveryToken.isNotBlank()) { "Sesi reset password tidak valid. Ulangi dari Lupa Password." }
        val conn = URL("$baseUrl/auth/v1/user").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "PUT"
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
            conn.setRequestProperty("Authorization", "Bearer $recoveryToken")
            conn.doOutput = true
            val bytes = json("password" to newPassword).toString().toByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                throw ApiException(obj.optString("msg", obj.optString("message", "Gagal mengubah kata sandi ($status).")), status)
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun request(method: String, path: String, body: JSONObject? = null): JSONObject =
        requestInternal(method, path, body, allowRefreshRetry = true)

    private suspend fun requestInternal(
        method: String,
        path: String,
        body: JSONObject? = null,
        allowRefreshRetry: Boolean = true
    ): JSONObject = withContext(Dispatchers.IO) {
        val isSupabase = baseUrl.contains("supabase.co")
        var targetMethod = method
        var targetPath = path
        var outBody = body
        var pendingAttachments = emptyList<JSONObject>()
        var pendingTaskIdForAttachment = ""
        var pendingAssignees: List<String>? = null

        fun collectPendingAttachments(source: JSONObject): List<JSONObject> {
            val list = mutableListOf<JSONObject>()
            source.optJSONArray("attachments")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { list += it }
            }
            source.optJSONObject("attachment")?.let { list += it }
            return list
        }

        fun extractAssignees(source: JSONObject): List<String>? {
            if (!source.has("assigneeIds")) return null
            val arr = source.optJSONArray("assigneeIds") ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).trim().takeIf { it.isNotBlank() }
            }.distinct()
        }

        fun mapReminderOffsets(source: JSONObject) {
            if (!source.has("reminderOffsets")) return
            val rawOff = source.remove("reminderOffsets")
            val offStr = when (rawOff) {
                is JSONArray -> (0 until rawOff.length()).mapNotNull { rawOff.opt(it)?.toString()?.toIntOrNull() }.joinToString(",")
                is String -> rawOff
                else -> ""
            }
            source.put("reminder_offsets", offStr)
        }

        if (isSupabase) {
            when {
                path == "/auth/login" -> {
                    targetMethod = "POST"
                    targetPath = "/auth/v1/token?grant_type=password"
                }
                path == "/auth/register" -> {
                    targetMethod = "POST"
                    targetPath = "/auth/v1/admin/users"
                    if (body != null) {
                        outBody = json(
                            "email" to body.optString("email"),
                            "password" to body.optString("password"),
                            "email_confirm" to true,
                            "user_metadata" to json(
                                "name" to body.optString("name"),
                                "role" to body.optString("role", "student"),
                                "identity_number" to body.optString("identityNumber"),
                                "class_name" to body.optString("className")
                            )
                        )
                    }
                }
                path == "/auth/logout" -> {
                    targetMethod = "POST"
                    targetPath = "/auth/v1/logout"
                }
                path == "/auth/forgot-password" -> {
                    targetMethod = "POST"
                    targetPath = "/auth/v1/recover?redirect_to=jadwalstudio%3A%2F%2Freset-password"
                }
                path == "/state" -> {
                    targetMethod = "POST"
                    targetPath = "/rest/v1/rpc/get_app_state"
                    outBody = JSONObject()
                }
                path == "/subjects" && method == "POST" -> {
                    val uid = currentUid()
                    targetPath = "/rest/v1/subjects"
                    outBody = JSONObject((body ?: JSONObject()).toString()).apply {
                        if (uid.isNotBlank()) put("user_id", uid)
                    }
                }
                path.startsWith("/subjects/") && (method == "PUT" || method == "PATCH") -> {
                    val id = path.substringAfter("/subjects/")
                    targetMethod = "PATCH"
                    targetPath = "/rest/v1/subjects?id=eq.$id"
                }
                path.startsWith("/subjects/") && method == "DELETE" -> {
                    val id = path.substringAfter("/subjects/")
                    targetPath = "/rest/v1/subjects?id=eq.$id"
                }
                path == "/tasks" && method == "POST" -> {
                    val uid = currentUid()
                    targetPath = "/rest/v1/tasks"
                    outBody = JSONObject((body ?: JSONObject()).toString()).apply {
                        if (uid.isNotBlank()) put("created_by", uid)
                        if (has("subjectId")) {
                            put("subject_id", remove("subjectId"))
                        }
                        if (has("groupId")) {
                            val gid = remove("groupId")
                            if (gid != null && gid != JSONObject.NULL && gid.toString().isNotBlank()) {
                                put("group_id", gid)
                            }
                        }
                        if (has("priority")) {
                            val p = opt("priority")
                            put("priority", if (p == true || p == 1 || p?.toString() == "true" || p?.toString() == "1") 1 else 0)
                        }
                        if (has("progress")) {
                            put("progress", optInt("progress").coerceIn(0, 100))
                        }
                        mapReminderOffsets(this)
                        pendingAttachments = collectPendingAttachments(this)
                        pendingAssignees = extractAssignees(this)
                        remove("attachment")
                        remove("attachments")
                        remove("assigneeIds")
                    }
                }
                path.matches(Regex("^/tasks/[^/]+/review$")) && method == "POST" -> {
                    val tid = path.removePrefix("/tasks/").substringBefore("/review")
                    targetMethod = "POST"
                    targetPath = "/rest/v1/rpc/review_group_task"
                    outBody = JSONObject().apply {
                        put("p_task_id", tid)
                        put("p_action", body?.optString("action") ?: "")
                        if (body?.has("leaderNote") == true) {
                            put("p_leader_note", body.optString("leaderNote"))
                        }
                    }
                }
                path.startsWith("/tasks/") && (method == "PUT" || method == "PATCH") -> {
                    val id = path.substringAfter("/tasks/")
                    pendingTaskIdForAttachment = id
                    targetMethod = "PATCH"
                    targetPath = "/rest/v1/tasks?id=eq.$id"
                    if (body != null) {
                        val mapped = JSONObject(body.toString())
                        pendingAttachments = collectPendingAttachments(mapped)
                        pendingAssignees = extractAssignees(mapped)
                        if (mapped.has("subjectId")) {
                            mapped.put("subject_id", mapped.remove("subjectId"))
                        }
                        if (mapped.has("groupId")) {
                            val gid = mapped.remove("groupId")
                            if (gid != null && gid != JSONObject.NULL && gid.toString().isNotBlank()) {
                                mapped.put("group_id", gid)
                            }
                        }
                        if (mapped.has("priority")) {
                            val p = mapped.opt("priority")
                            mapped.put("priority", if (p == true || p == 1 || p?.toString() == "true" || p?.toString() == "1") 1 else 0)
                        }
                        if (mapped.has("progress")) {
                            mapped.put("progress", mapped.optInt("progress").coerceIn(0, 100))
                        }
                        if (mapped.has("approvalStatus")) {
                            mapped.put("approval_status", mapped.remove("approvalStatus"))
                        }
                        if (mapped.has("leaderNote")) {
                            mapped.put("leader_note", mapped.remove("leaderNote"))
                        }
                        if (mapped.has("submittedBy")) {
                            val sb = mapped.remove("submittedBy")
                            if (sb != null && sb.toString().isNotBlank()) {
                                mapped.put("submitted_by", sb)
                            }
                        }
                        mapReminderOffsets(mapped)
                        mapped.remove("attachment")
                        mapped.remove("attachments")
                        mapped.remove("assigneeIds")
                        outBody = mapped
                    }
                }
                path.startsWith("/tasks/") && method == "DELETE" -> {
                    val id = path.substringAfter("/tasks/")
                    targetPath = "/rest/v1/tasks?id=eq.$id"
                }
                path == "/schedules" && method == "POST" -> {
                    val uid = currentUid()
                    targetPath = "/rest/v1/schedules"
                    outBody = JSONObject((body ?: JSONObject()).toString()).apply {
                        if (uid.isNotBlank()) put("user_id", uid)
                        if (has("subjectId")) put("subject_id", remove("subjectId"))
                        if (has("startTime")) put("start_time", remove("startTime"))
                        if (has("endTime")) put("end_time", remove("endTime"))
                    }
                }
                path.startsWith("/schedules/") && (method == "PUT" || method == "PATCH") -> {
                    val id = path.substringAfter("/schedules/")
                    targetMethod = "PATCH"
                    targetPath = "/rest/v1/schedules?id=eq.$id"
                    if (body != null) {
                        val mapped = JSONObject(body.toString())
                        if (mapped.has("subjectId")) mapped.put("subject_id", mapped.remove("subjectId"))
                        if (mapped.has("startTime")) mapped.put("start_time", mapped.remove("startTime"))
                        if (mapped.has("endTime")) mapped.put("end_time", mapped.remove("endTime"))
                        outBody = mapped
                    }
                }
                path.startsWith("/schedules/") && method == "DELETE" -> {
                    val id = path.substringAfter("/schedules/")
                    targetPath = "/rest/v1/schedules?id=eq.$id"
                }
                path == "/groups" && method == "POST" -> {
                    val uid = currentUid()
                    targetPath = "/rest/v1/groups"
                    outBody = JSONObject((body ?: JSONObject()).toString()).apply {
                        if (optString("id").isBlank()) {
                            put("id", java.util.UUID.randomUUID().toString())
                        }
                        if (uid.isNotBlank()) put("owner_id", uid)
                        if (optString("invite_code").isBlank()) {
                            put("invite_code", generateInviteCode())
                        }
                    }
                }
                path == "/groups/join" && method == "POST" -> {
                    targetPath = "/rest/v1/rpc/join_group_by_code"
                }
                path.matches(Regex("^/groups/[^/]+/invite$")) && method == "POST" -> {
                    val gid = path.removePrefix("/groups/").substringBefore("/invite")
                    targetMethod = "PATCH"
                    targetPath = "/rest/v1/groups?id=eq.$gid"
                    outBody = json("invite_code" to generateInviteCode())
                }
                path.matches(Regex("^/groups/[^/]+/transfer-ownership$")) && method == "POST" -> {
                    val gid = path.removePrefix("/groups/").substringBefore("/transfer-ownership")
                    targetMethod = "POST"
                    targetPath = "/rest/v1/rpc/transfer_group_ownership"
                    outBody = json(
                        "p_group_id" to gid,
                        "p_new_owner_id" to (body?.optString("newOwnerId") ?: "")
                    )
                }
                path.matches(Regex("^/groups/[^/]+/logs$")) && method == "POST" -> {
                    val gid = path.removePrefix("/groups/").substringBefore("/logs")
                    val uid = currentUid()
                    targetPath = "/rest/v1/group_logs"
                    outBody = JSONObject((body ?: JSONObject()).toString()).apply {
                        put("group_id", gid)
                        if (uid.isNotBlank()) put("created_by", uid)
                        if (has("actionItems")) put("action_items", remove("actionItems"))
                        if (has("nextMeetingDate")) put("next_meeting_date", remove("nextMeetingDate"))
                    }
                }
                path.matches(Regex("^/groups/[^/]+/members/[^/]+$")) && method == "DELETE" -> {
                    val rest = path.removePrefix("/groups/")
                    val gid = rest.substringBefore("/members/")
                    val mid = rest.substringAfter("/members/")
                    targetPath = "/rest/v1/group_members?group_id=eq.$gid&user_id=eq.$mid"
                }
                path.matches(Regex("^/groups/[^/]+$")) && method == "DELETE" -> {
                    val gid = path.substringAfter("/groups/")
                    targetPath = "/rest/v1/groups?id=eq.$gid"
                }
                path.startsWith("/logs/") && method == "DELETE" -> {
                    val lid = path.substringAfter("/logs/")
                    targetPath = "/rest/v1/group_logs?id=eq.$lid"
                }
                path == "/profile/photo" && method == "PUT" -> {
                    val uid = currentUid()
                    targetMethod = "PATCH"
                    targetPath = "/rest/v1/profiles?id=eq.$uid"
                    outBody = json("photo_url" to (body?.optString("photo") ?: ""))
                }
            }
        }

        val isAuthLifecyclePath = path in listOf("/auth/login", "/auth/register", "/auth/logout", "/auth/forgot-password") ||
            targetPath.startsWith("/auth/v1/admin/")
        if (isSupabase && !isAuthLifecyclePath && token.isNotBlank()) {
            ensureValidSupabaseToken()
        }

        var needsRefreshRetry = false
        var parsedResult = JSONObject()
        val connection = URL(baseUrl + targetPath).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = targetMethod
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            if (isSupabase) {
                if (targetPath.startsWith("/auth/v1/admin/")) {
                    connection.setRequestProperty("apikey", BuildConfig.SUPABASE_SECRET_KEY)
                    connection.setRequestProperty("Authorization", "Bearer ${BuildConfig.SUPABASE_SECRET_KEY}")
                } else {
                    connection.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                    if ((targetMethod == "POST" || targetMethod == "PATCH") && !targetPath.contains("/auth/") && !targetPath.contains("/rpc/")) {
                        // Use return=minimal on /groups POST so INSERT avoids RETURNING * before AFTER INSERT trigger populates group_members
                        val prefer = if (targetPath == "/rest/v1/groups" && targetMethod == "POST") "return=minimal" else "return=representation"
                        connection.setRequestProperty("Prefer", prefer)
                    }
                    if (token.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $token")
                }
            } else if (token.isNotEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer $token")
            }
            if (outBody != null && (targetMethod == "POST" || targetMethod == "PUT" || targetMethod == "PATCH")) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                val bytes = outBody.toString().toByteArray()
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val rawText = stream?.bufferedReader()?.use { it.readText() } ?: ""
            parsedResult = when {
                rawText.isBlank() -> JSONObject()
                rawText.trim().startsWith("[") -> {
                    val array = JSONArray(rawText)
                    if (array.length() > 0 && array.get(0) is JSONObject) array.getJSONObject(0)
                    else json("items" to array)
                }
                rawText.trim().startsWith("{") -> JSONObject(rawText)
                else -> json("message" to rawText)
            }
            if (status !in 200..299) {
                if (isSupabase && allowRefreshRetry && !isAuthLifecyclePath && isExpiredTokenError(status, rawText)) {
                    if (tryRefreshSession()) {
                        needsRefreshRetry = true
                    } else {
                        throw ApiException("Sesi Anda telah berakhir. Silakan masuk kembali.", 401)
                    }
                } else {
                    val friendlyMsg = when {
                        isSupabase && path == "/auth/register" &&
                            (rawText.contains("already been registered", ignoreCase = true) || rawText.contains("email_exists", ignoreCase = true)) ->
                            "Alamat Gmail ini sudah terdaftar. Silakan langsung Masuk atau gunakan Lupa Password."
                        isSupabase && path == "/auth/register" &&
                            (rawText.contains("Database error creating new user", ignoreCase = true) || rawText.contains("profiles_identity_number_unique_idx", ignoreCase = true)) ->
                            "NIS / NIP ini sudah terdaftar pada akun lain. Silakan langsung Masuk dengan NIS / NIP Anda."
                        isSupabase && path == "/auth/login" &&
                            rawText.contains("Invalid login credentials", ignoreCase = true) ->
                            "Password yang dimasukkan salah. Silakan coba lagi atau pilih Lupa Password."
                        else -> parsedResult.optString("msg", parsedResult.optString("message", parsedResult.optString("error", "Permintaan gagal ($status).")))
                    }
                    throw ApiException(friendlyMsg, status)
                }
            }
            if (!needsRefreshRetry) {
                if (isSupabase && path == "/groups" && method == "POST" && !parsedResult.has("id") && outBody != null) {
                    return@withContext outBody
                }
                if (isSupabase && path == "/auth/login") {
                    val accessToken = parsedResult.optString("access_token", "")
                    val loginRefreshToken = parsedResult.optString("refresh_token", "")
                    val userObj = parsedResult.optJSONObject("user")
                    val userMapped = if (userObj != null) {
                        val meta = userObj.optJSONObject("user_metadata")
                        json(
                            "id" to userObj.optString("id"),
                            "email" to userObj.optString("email"),
                            "name" to (meta?.optString("name")?.takeIf { it.isNotBlank() } ?: userObj.optString("email").substringBefore('@')),
                            "role" to (meta?.optString("role")?.takeIf { it.isNotBlank() } ?: "student"),
                            "identity_number" to (meta?.optString("identity_number") ?: ""),
                            "class_name" to (meta?.optString("class_name") ?: "")
                        )
                    } else JSONObject()
                    return@withContext json("token" to accessToken, "refresh_token" to loginRefreshToken, "user" to userMapped)
                }
                if (isSupabase && path == "/auth/register") {
                    val createdId = parsedResult.optString("id")
                    val regName = body?.optString("name") ?: ""
                    val regEmail = body?.optString("email") ?: ""
                    val regRole = body?.optString("role", "student")?.takeIf { it == "teacher" } ?: "student"
                    val regIdentity = body?.optString("identityNumber").orEmpty().filter { it.isDigit() }
                    val regClass = body?.optString("className").orEmpty()
                    if (createdId.isNotBlank()) {
                        try {
                            val profileConn = URL("$baseUrl/rest/v1/profiles").openConnection() as HttpURLConnection
                            profileConn.requestMethod = "POST"
                            profileConn.setRequestProperty("apikey", BuildConfig.SUPABASE_SECRET_KEY)
                            profileConn.setRequestProperty("Authorization", "Bearer ${BuildConfig.SUPABASE_SECRET_KEY}")
                            profileConn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                            profileConn.setRequestProperty("Prefer", "resolution=merge-duplicates")
                            profileConn.doOutput = true
                            val pJson = json(
                                "id" to createdId,
                                "name" to regName,
                                "email" to regEmail,
                                "role" to regRole,
                                "class_name" to regClass
                            ).apply {
                                if (regIdentity.isNotBlank()) put("identity_number", regIdentity)
                            }
                            val pBytes = pJson.toString().toByteArray()
                            profileConn.setFixedLengthStreamingMode(pBytes.size)
                            profileConn.outputStream.use { it.write(pBytes) }
                            profileConn.responseCode
                            profileConn.disconnect()
                        } catch (_: Exception) {}
                    }
                }
                if (isSupabase && path == "/state" && !parsedResult.has("logs") && token.isNotEmpty()) {
                    try {
                        val logsConn = URL("$baseUrl/rest/v1/group_logs?select=*&order=created_at.asc").openConnection() as HttpURLConnection
                        logsConn.requestMethod = "GET"
                        logsConn.connectTimeout = 10000
                        logsConn.readTimeout = 15000
                        logsConn.setRequestProperty("Accept", "application/json")
                        logsConn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                        logsConn.setRequestProperty("Authorization", "Bearer $token")
                        if (logsConn.responseCode in 200..299) {
                            val logsText = logsConn.inputStream.bufferedReader().use { it.readText() }.trim()
                            if (logsText.startsWith("[")) {
                                parsedResult.put("logs", JSONArray(logsText))
                            }
                        }
                        logsConn.disconnect()
                    } catch (_: Exception) {}
                }
                val savedTaskId = parsedResult.optString("id").ifBlank { pendingTaskIdForAttachment }
                if (isSupabase && pendingAssignees != null && savedTaskId.isNotBlank()) {
                    syncTaskAssignees(savedTaskId, pendingAssignees)
                }
                if (pendingAttachments.isNotEmpty() && savedTaskId.isNotBlank()) {
                    val persisted = persistTaskAttachments(savedTaskId, pendingAttachments)
                    if (isSupabase && token.isNotBlank() && persisted.isNotEmpty()) {
                        uploadTaskAttachmentsToSupabase(savedTaskId, persisted)
                    }
                }
            }
        } catch (error: ApiException) { throw error }
        catch (error: Exception) { throw ApiException(error.message ?: "Tidak dapat menghubungi server. Periksa koneksi dan alamat server, lalu coba lagi.") }
        finally { connection.disconnect() }
        if (needsRefreshRetry) {
            return@withContext requestInternal(method, path, body, allowRefreshRetry = false)
        }
        return@withContext parsedResult
    }

    private fun syncTaskAssignees(taskId: String, assigneeIds: List<String>) {
        if (taskId.isBlank() || token.isBlank()) return
        runCatching {
            val delConn = URL("$baseUrl/rest/v1/task_members?task_id=eq.$taskId").openConnection() as HttpURLConnection
            delConn.requestMethod = "DELETE"
            delConn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
            delConn.setRequestProperty("Authorization", "Bearer $token")
            delConn.responseCode
            delConn.disconnect()

            if (assigneeIds.isNotEmpty()) {
                val arr = JSONArray()
                assigneeIds.distinct().forEach { uid ->
                    arr.put(json("task_id" to taskId, "user_id" to uid))
                }
                val insConn = URL("$baseUrl/rest/v1/task_members").openConnection() as HttpURLConnection
                insConn.requestMethod = "POST"
                insConn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                insConn.setRequestProperty("Authorization", "Bearer $token")
                insConn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                insConn.setRequestProperty("Prefer", "resolution=ignore-duplicates")
                insConn.doOutput = true
                val bytes = arr.toString().toByteArray()
                insConn.setFixedLengthStreamingMode(bytes.size)
                insConn.outputStream.use { it.write(bytes) }
                insConn.responseCode
                insConn.disconnect()
            }
        }
    }

    suspend fun syncSchoolSchedule(): Int = withContext(Dispatchers.IO) {
        val res = request("POST", "/rest/v1/rpc/sync_school_schedule", JSONObject())
        res.optInt("inserted", 0)
    }

    suspend fun sendTaskWarning(
        taskId: String,
        groupId: String,
        targetUserIds: List<String>,
        message: String
    ) = withContext(Dispatchers.IO) {
        ensureValidSupabaseToken()
        val uid = currentUid()
        require(uid.isNotBlank() && taskId.isNotBlank() && groupId.isNotBlank()) { "Data peringatan tidak lengkap." }
        val cleanTargets = targetUserIds.distinct().filter { it.isNotBlank() }
        require(cleanTargets.isNotEmpty()) { "Pilih minimal satu anggota yang ditugaskan." }
        require(message.isNotBlank()) { "Pesan peringatan wajib diisi." }
        val arr = JSONArray()
        cleanTargets.forEach { tid ->
            arr.put(
                json(
                    "task_id" to taskId,
                    "group_id" to groupId,
                    "sender_id" to uid,
                    "target_user_id" to tid,
                    "message" to message.trim()
                )
            )
        }
        val conn = URL("$baseUrl/rest/v1/task_warnings").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.doOutput = true
            val bytes = arr.toString().toByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val status = conn.responseCode
            if (status !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val msg = runCatching { JSONObject(err).optString("message") }.getOrDefault("").ifBlank { "Gagal mengirim peringatan ($status)." }
                throw ApiException(msg, status)
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun markWarningRead(warningId: String) = withContext(Dispatchers.IO) {
        if (warningId.isBlank() || token.isBlank()) return@withContext
        runCatching {
            val conn = URL("$baseUrl/rest/v1/task_warnings?id=eq.$warningId").openConnection() as HttpURLConnection
            conn.requestMethod = "PATCH"
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.doOutput = true
            val nowIso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date())
            val bytes = json("read_at" to nowIso).toString().toByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            conn.responseCode
            conn.disconnect()
        }
    }

    suspend fun uploadClassroomFile(
        uri: android.net.Uri,
        folder: String,
        maxBytes: Long = 25L * 1024 * 1024
    ): JSONObject = withContext(Dispatchers.IO) {
        ensureValidSupabaseToken()
        val (origName, mime, totalBytes) = validateAnySubmissionFile(context, uri, maxBytes)
        val safeName = origName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file" }
        val cleanFolder = folder.trim('/').replace(Regex("[^A-Za-z0-9_/-]"), "_")
        val objectPath = "$cleanFolder/${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}_$safeName"
        val conn = URL("$baseUrl/storage/v1/object/classroom_files/$objectPath").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20000
            conn.readTimeout = 120000
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Content-Type", mime)
            conn.setRequestProperty("x-upsert", "true")
            conn.doOutput = true
            conn.setChunkedStreamingMode(64 * 1024)
            context.contentResolver.openInputStream(uri)?.use { input ->
                conn.outputStream.use { output ->
                    val buf = ByteArray(16384)
                    var read = input.read(buf)
                    while (read != -1) {
                        output.write(buf, 0, read)
                        read = input.read(buf)
                    }
                }
            } ?: throw IllegalArgumentException("File tidak dapat dibuka untuk diunggah.")
            val status = conn.responseCode
            if (status !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val msg = runCatching { JSONObject(err).optString("message") }.getOrDefault("").ifBlank { "Gagal mengunggah file ($status)." }
                throw ApiException(msg, status)
            }
            json(
                "name" to origName,
                "url" to "$baseUrl/storage/v1/object/public/classroom_files/$objectPath",
                "mime" to mime,
                "size" to totalBytes
            )
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadRemoteFile(url: String, fileName: String, mime: String): Pair<File, String> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "classroom_downloads").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "lampiran" }
        val target = File(dir, "${url.hashCode().and(0x7fffffff)}_$safeName")
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 60000
            if (url.startsWith(baseUrl) && token.isNotBlank()) {
                conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
                conn.setRequestProperty("Authorization", "Bearer $token")
            }
            val code = conn.responseCode
            if (code !in 200..299) throw ApiException("Gagal mengunduh file ($code).", code)
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buf = ByteArray(16384)
                    var read = input.read(buf)
                    while (read != -1) {
                        output.write(buf, 0, read)
                        read = input.read(buf)
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        val finalMime = mime.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: mimeForExt(fileName.substringAfterLast('.', ""))
        target to finalMime
    }

    suspend fun createClassroom(name: String, subjectName: String, description: String): JSONObject {
        val uid = currentUid()
        require(uid.isNotBlank()) { "Akun tidak valid." }
        require(name.isNotBlank()) { "Nama kelas wajib diisi." }
        return request(
            "POST",
            "/rest/v1/classrooms",
            json(
                "teacher_id" to uid,
                "name" to name.trim(),
                "subject_name" to subjectName.trim(),
                "description" to description.trim(),
                "invite_code" to "CLS" + generateInviteCode().take(6)
            )
        )
    }

    suspend fun deleteClassroom(classroomId: String) {
        request("DELETE", "/rest/v1/classrooms?id=eq.$classroomId")
    }

    suspend fun joinClassroom(codeOrLink: String): JSONObject {
        require(codeOrLink.isNotBlank()) { "Masukkan kode atau link kelas." }
        return request("POST", "/rest/v1/rpc/join_classroom_by_code", json("p_code" to codeOrLink.trim()))
    }

    suspend fun createClassroomTask(
        classroomId: String,
        title: String,
        description: String,
        notes: String,
        deadline: String,
        reminderOffsets: List<Int>,
        attachments: List<JSONObject>
    ): JSONObject {
        val uid = currentUid()
        require(uid.isNotBlank() && classroomId.isNotBlank()) { "Data kelas tidak lengkap." }
        require(title.isNotBlank()) { "Judul tugas kelas wajib diisi." }
        val normalizedDeadline = com.jadwalstudio.app.utils.TaskDateUtils.normalizeDeadline(deadline)
        require(normalizedDeadline.isNotBlank()) { "Deadline wajib diisi." }
        val attArray = JSONArray().apply { attachments.forEach { put(it) } }
        return request(
            "POST",
            "/rest/v1/classroom_tasks",
            json(
                "classroom_id" to classroomId,
                "created_by" to uid,
                "title" to title.trim(),
                "description" to description.trim(),
                "notes" to notes.trim(),
                "deadline" to normalizedDeadline,
                "reminder_offsets" to com.jadwalstudio.app.utils.TaskProgressUtils.formatReminderOffsets(reminderOffsets),
                "attachments" to attArray
            )
        )
    }

    suspend fun deleteClassroomTask(taskId: String) {
        request("DELETE", "/rest/v1/classroom_tasks?id=eq.$taskId")
    }

    suspend fun submitClassroomTask(
        classroomTaskId: String,
        submissionName: String,
        notes: String,
        uploadedFile: JSONObject,
        isEdit: Boolean
    ): JSONObject {
        val uid = currentUid()
        require(uid.isNotBlank()) { "Akun tidak valid." }
        require(submissionName.isNotBlank()) { "Nama pengumpulan tugas wajib diisi." }
        val fileUrl = uploadedFile.optString("url")
        require(fileUrl.isNotBlank()) { "Pilih file tugas untuk diunggah." }
        return if (isEdit) {
            request(
                "PATCH",
                "/rest/v1/classroom_submissions?classroom_task_id=eq.$classroomTaskId&student_id=eq.$uid",
                json(
                    "submission_name" to submissionName.trim(),
                    "notes" to notes.trim(),
                    "file_name" to uploadedFile.optString("name", "tugas"),
                    "file_url" to fileUrl,
                    "file_mime" to uploadedFile.optString("mime", "application/octet-stream"),
                    "file_size" to uploadedFile.optLong("size", 0L)
                )
            )
        } else {
            request(
                "POST",
                "/rest/v1/classroom_submissions",
                json(
                    "classroom_task_id" to classroomTaskId,
                    "student_id" to uid,
                    "submission_name" to submissionName.trim(),
                    "notes" to notes.trim(),
                    "file_name" to uploadedFile.optString("name", "tugas"),
                    "file_url" to fileUrl,
                    "file_mime" to uploadedFile.optString("mime", "application/octet-stream"),
                    "file_size" to uploadedFile.optLong("size", 0L)
                )
            )
        }
    }

    suspend fun attachment(uri: String, suppliedName: String?): JSONObject = withContext(Dispatchers.IO) {
        val parsed = android.net.Uri.parse(uri)
        var name = suppliedName ?: ""
        context.contentResolver.query(parsed, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0)
        }
        require(name.substringAfterLast('.', "").lowercase() in listOf("pdf", "jpg", "jpeg", "png", "docx")) {
            "Lampiran harus PDF, JPG, PNG, atau DOCX."
        }
        val bytes = context.contentResolver.openInputStream(parsed)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var count = input.read(buffer)
            while (count != -1) {
                require(output.size() + count <= 10 * 1024 * 1024) { "Lampiran maksimal 10 MB." }
                output.write(buffer, 0, count)
                count = input.read(buffer)
            }
            output.toByteArray()
        } ?: throw IllegalArgumentException("Lampiran tidak dapat dibaca. Pilih ulang file.")
        require(bytes.isNotEmpty()) { "Lampiran kosong." }
        json("name" to name, "content" to Base64.encodeToString(bytes, Base64.NO_WRAP))
    }

    suspend fun downloadAttachment(id: String, taskId: String = ""): Pair<File, String> {
        localAttachmentFileById(taskId, id)?.let { return it }
        if (baseUrl.contains("supabase.co")) {
            val fromState = state.items("tasks").asSequence()
                .flatMap { it.items("attachments").asSequence() }
                .firstOrNull { it.optString("id") == id }
            val attObj = if (fromState != null && (fromState.optString("url").isNotBlank() || fromState.optString("storage_path").isNotBlank())) {
                fromState
            } else {
                request("GET", "/rest/v1/attachments?id=eq.$id&select=*")
            }
            val storagePath = attObj.optString("storage_path")
            val url = attObj.optString("url").ifBlank {
                if (storagePath.isNotBlank()) "$baseUrl/storage/v1/object/public/attachments/$storagePath" else ""
            }
            val name = attObj.optString("name", "lampiran")
            val mime = attObj.optString("mime", "")
            require(url.isNotBlank()) { "Lampiran tidak ditemukan di server." }
            return downloadRemoteFile(url, name, mime)
        }
        val result = request("GET", "/attachments/$id")
        return withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "attachments").apply { mkdirs() }
            val extension = result.getString("name").substringAfterLast('.').lowercase()
            require(extension in listOf("pdf", "jpg", "jpeg", "png", "docx"))
            val target = File(directory, "$id.$extension")
            target.writeBytes(Base64.decode(result.getString("content"), Base64.DEFAULT))
            target to result.getString("mime")
        }
    }
}

private class Vault {
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("jadwalstudio.session.v1", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("jadwalstudio.session.v1", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return Base64.encodeToString(cipher.iv + cipher.doFinal(value.toByteArray()), Base64.NO_WRAP)
    }
    fun decrypt(value: String): String {
        val bytes = Base64.decode(value, Base64.DEFAULT)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size)).toString(Charsets.UTF_8)
    }
}
