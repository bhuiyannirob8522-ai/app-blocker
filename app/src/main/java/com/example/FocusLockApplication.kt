package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.FocusDatabase
import com.example.data.FocusPreferences
import com.example.data.FocusRepository
import com.example.data.InstalledAppsRepository

class AppContainer(application: Application) {
    val database: FocusDatabase = FocusDatabase.getInstance(application)
    val preferences: FocusPreferences = FocusPreferences(application)
    val installedAppsRepository: InstalledAppsRepository = InstalledAppsRepository(application)
    val focusRepository: FocusRepository = FocusRepository(
        dao = database.focusDao(),
        preferences = preferences,
        installedAppsRepo = installedAppsRepository,
    )
}

class FocusLockApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_FOCUS_TIMER,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_FOCUS_TIMER = "focus_timer_channel"
    }
}
