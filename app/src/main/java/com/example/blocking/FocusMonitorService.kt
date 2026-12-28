package com.example.blocking

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.FocusLockApplication
import com.example.MainActivity
import com.example.R
import com.example.data.FocusRepository
import com.example.util.BengaliFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private lateinit var repository: FocusRepository
    private var lastDetectedBlockMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = (application as FocusLockApplication).container.focusRepository
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val snap = repository.preferences.readSnapshot()
        if (!snap.isActive) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildActiveNotification(
            remainingMillis = snap.remainingMillis(),
            blockedCount = snap.blockedPackages.size,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startMonitorLoop()
        return START_STICKY
    }

    private fun startMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                val snap = repository.preferences.readSnapshot()
                if (!snap.isActive) {
                    stopSelf()
                    break
                }

                val remaining = snap.remainingMillis()
                if (remaining <= 0L) {
                    val finished = repository.recordCompletedSessionIfNeeded()
                    if (finished != null) {
                        showCompletionNotification(finished.durationMinutes)
                    }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                // Update ongoing notification
                updateNotification(remaining, snap.blockedPackages.size)

                // Usage Access dual-layer blocking fallback
                if (PermissionHelper.isUsageAccessGranted(this@FocusMonitorService)) {
                    val foregroundPkg = queryCurrentForegroundPackage()
                    if (foregroundPkg != null &&
                        foregroundPkg != packageName &&
                        snap.blockedPackages.contains(foregroundPkg)
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastDetectedBlockMs > 1200L) {
                            lastDetectedBlockMs = now
                            launchBlockOverlay(foregroundPkg)
                        }
                    }
                }

                delay(1000L)
            }
        }
    }

    private fun queryCurrentForegroundPackage(): String? {
        return try {
            val usm = getSystemService(UsageStatsManager::class.java) ?: return null
            val end = System.currentTimeMillis()
            val begin = end - 10_000L
            val events = usm.queryEvents(begin, end)
            var latestPkg: String? = null
            var latestTime = 0L
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isForeground =
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                        @Suppress("DEPRECATION")
                        (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                if (isForeground && event.timeStamp >= latestTime) {
                    latestTime = event.timeStamp
                    latestPkg = event.packageName
                }
            }
            latestPkg
        } catch (_: Exception) {
            null
        }
    }

    private fun launchBlockOverlay(blockedPackage: String) {
        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            putExtra(BlockOverlayActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
            putExtra(BlockOverlayActivity.EXTRA_IS_SETTINGS_BLOCK, false)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION,
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun buildActiveNotification(remainingMillis: Long, blockedCount: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val remainingText = BengaliFormat.formatRemainingTime(remainingMillis)
        val countText = BengaliFormat.formatInt(blockedCount)

        return NotificationCompat.Builder(this, FocusLockApplication.CHANNEL_FOCUS_TIMER)
            .setSmallIcon(R.drawable.ic_notif_lock)
            .setContentTitle(getString(R.string.notification_title_active))
            .setContentText(getString(R.string.notification_text_remaining, remainingText, countText))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(remainingMillis: Long, blockedCount: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildActiveNotification(remainingMillis, blockedCount))
    }

    private fun showCompletionNotification(durationMinutes: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            1,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(this, FocusLockApplication.CHANNEL_FOCUS_TIMER)
            .setSmallIcon(R.drawable.ic_notif_lock)
            .setContentTitle(getString(R.string.notification_title_complete))
            .setContentText(
                getString(
                    R.string.notification_text_complete,
                    BengaliFormat.formatInt(durationMinutes),
                )
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(COMPLETE_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val COMPLETE_NOTIFICATION_ID = 1002

        fun start(context: Context) {
            val intent = Intent(context, FocusMonitorService::class.java)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
            }
        }
    }
}
