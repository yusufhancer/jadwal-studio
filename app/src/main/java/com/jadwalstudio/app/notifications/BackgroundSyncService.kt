package com.jadwalstudio.app.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.jadwalstudio.app.MainActivity
import com.jadwalstudio.app.R
import com.jadwalstudio.app.data.StudioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps real-time classroom/warning sync and brutal-vibrating alerts alive while the user is
 * outside the app or switching to other apps.
 */
class BackgroundSyncService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        promoteToForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            syncJob?.cancel()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        promoteToForeground()
        startSyncLoop()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Schedule an exact fallback sync check if user swipes the app away from Recents.
        runCatching {
            val repo = StudioRepository(applicationContext)
            if (repo.signedIn) {
                ReminderScheduler.scheduleBackgroundSync(applicationContext, 3_000L)
            }
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        syncJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
            val channel = NotificationChannel(
                CHANNEL_MONITOR_ID,
                "Pemantau Latar Belakang",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menjaga notifikasi tugas kelas dan pengingat tetap aktif di luar aplikasi"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }

        val tapIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi = PendingIntent.getActivity(
            this,
            SERVICE_NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_MONITOR_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setPriority(Notification.PRIORITY_MIN)
                .setSound(null)
                .setVibrate(null)
        }

        val notif = builder
            .setSmallIcon(R.drawable.logo_header)
            .setContentTitle("JadwalStudio Aktif")
            .setContentText("Siap menerima notifikasi tugas baru & pengingat")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, SERVICE_NOTIFICATION_ID, notif, fgsType)
    }

    private fun startSyncLoop() {
        if (syncJob?.isActive == true) return
        syncJob = serviceScope.launch {
            val repo = StudioRepository(applicationContext)
            var lastStateFingerprint = repo.state.toString().hashCode()
            while (isActive) {
                if (!repo.signedIn) {
                    ServiceCompat.stopForeground(this@BackgroundSyncService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                if (!appInForeground) {
                    val ok = runCatching { repo.refreshQuietly() }.getOrDefault(false)
                    if (ok) {
                        runCatching { repo.notifyIncomingAlerts() }
                        val newFingerprint = repo.state.toString().hashCode()
                        if (newFingerprint != lastStateFingerprint) {
                            lastStateFingerprint = newFingerprint
                            runCatching { ReminderScheduler.syncAllFromRepositoryState(applicationContext, repo) }
                        }
                    }
                } else {
                    lastStateFingerprint = repo.state.toString().hashCode()
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    companion object {
        const val ACTION_STOP = "com.jadwalstudio.app.ACTION_STOP_SYNC_SERVICE"
        private const val CHANNEL_MONITOR_ID = "jadwalstudio_sync_monitor_v1"
        private const val SERVICE_NOTIFICATION_ID = 940_001
        private const val POLL_INTERVAL_MS = 5_000L

        @Volatile
        var appInForeground: Boolean = false

        fun start(context: Context) {
            val intent = Intent(context, BackgroundSyncService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, BackgroundSyncService::class.java))
            }
        }
    }
}
