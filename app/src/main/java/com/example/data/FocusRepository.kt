package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class FocusRepository(
    private val dao: FocusDao,
    val preferences: FocusPreferences,
    val installedAppsRepo: InstalledAppsRepository,
) {
    val blockedApps: Flow<List<BlockedAppEntity>> = dao.observeBlockedApps()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val sessionFlow: StateFlow<ActiveSessionSnapshot> = preferences.sessionFlow

    suspend fun toggleBlockedApp(app: InstalledAppInfo, selected: Boolean) {
        if (preferences.isSessionRunningRightNow()) return
        if (selected) {
            dao.insertBlockedApp(
                BlockedAppEntity(packageName = app.packageName, appLabel = app.label)
            )
        } else {
            dao.deleteBlockedApp(app.packageName)
        }
        syncBlockedPackagesToPrefs()
    }

    suspend fun clearAllBlockedApps() {
        if (preferences.isSessionRunningRightNow()) return
        dao.clearAllBlockedApps()
        preferences.updateBlockedPackages(emptySet())
    }

    suspend fun syncBlockedPackagesToPrefs() {
        val pkgs = dao.getBlockedPackageNames().toSet()
        preferences.updateBlockedPackages(pkgs)
    }

    suspend fun recordCompletedSessionIfNeeded(): FocusSessionEntity? {
        val snap = preferences.readSnapshot()
        if (!snap.isActive) return null
        if (System.currentTimeMillis() < snap.endEpochMs) return null
        val finished = preferences.markSessionExpiredAndClear() ?: return null
        val entity = FocusSessionEntity(
            startEpochMs = finished.startEpochMs,
            endEpochMs = finished.endEpochMs,
            durationMinutes = finished.durationMinutes,
            blockedAppCount = finished.blockedPackages.size,
            blockedAppNamesCsv = finished.blockedAppNamesCsv,
            completed = true,
        )
        dao.insertFocusSession(entity)
        return entity
    }
}
