package com.example.ui

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.FocusLockApplication
import com.example.blocking.FocusMonitorService
import com.example.blocking.PermissionHelper
import com.example.blocking.PermissionStatus
import com.example.data.ActiveSessionSnapshot
import com.example.data.BlockedAppEntity
import com.example.data.FocusRepository
import com.example.data.FocusSessionEntity
import com.example.data.InstalledAppInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppFilterMode { ALL, SELECTED }

data class MainUiState(
    val isLoadingApps: Boolean = true,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val searchQuery: String = "",
    val filterMode: AppFilterMode = AppFilterMode.ALL,
    val selectedDurationMinutes: Int = 15,
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val session: ActiveSessionSnapshot = ActiveSessionSnapshot(),
    val nowEpochMs: Long = System.currentTimeMillis(),
    val blockedApps: List<BlockedAppEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val showOnboarding: Boolean = false,
) {
    val isSessionCurrentlyRunning: Boolean
        get() = session.isActive && nowEpochMs < session.endEpochMs

    val remainingMillis: Long
        get() = if (isSessionCurrentlyRunning) (session.endEpochMs - nowEpochMs).coerceAtLeast(0L) else 0L

    val sessionProgress: Float
        get() = if (isSessionCurrentlyRunning) session.progress(nowEpochMs) else 0f

    val selectedPackages: Set<String>
        get() = blockedApps.map { it.packageName }.toSet()

    val filteredApps: List<InstalledAppInfo>
        get() {
            val q = searchQuery.trim().lowercase()
            return installedApps.filter { app ->
                val matchesFilter = when (filterMode) {
                    AppFilterMode.ALL -> true
                    AppFilterMode.SELECTED -> app.isSelected
                }
                val matchesQuery = q.isEmpty() ||
                    app.label.lowercase().contains(q) ||
                    app.packageName.lowercase().contains(q)
                matchesFilter && matchesQuery
            }
        }
}

class MainViewModel(
    application: Application,
    private val repository: FocusRepository,
) : AndroidViewModel(application) {

    private val _installedAppsRaw = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _searchQuery = MutableStateFlow("")
    private val _filterMode = MutableStateFlow(AppFilterMode.ALL)
    private val _selectedDurationMinutes = MutableStateFlow(repository.preferences.getSelectedDurationMinutes())
    private val _permissionStatus = MutableStateFlow(PermissionHelper.getStatus(application))
    private val _nowEpochMs = MutableStateFlow(System.currentTimeMillis())
    private val _showOnboarding = MutableStateFlow(
        !repository.preferences.isOnboardingDone() &&
            !PermissionHelper.getStatus(application).canBlockApps
    )

    private val _blockedApps: StateFlow<List<BlockedAppEntity>> = repository.blockedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _focusSessions: StateFlow<List<FocusSessionEntity>> = repository.focusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<MainUiState> = combine(
        combine(_installedAppsRaw, _isLoadingApps, _searchQuery, _filterMode) { apps, loading, query, filter ->
            AppsControlTuple(apps, loading, query, filter)
        },
        combine(_selectedDurationMinutes, _permissionStatus, _nowEpochMs, _showOnboarding) { dur, perm, now, onboard ->
            MetaControlTuple(dur, perm, now, onboard)
        },
        repository.sessionFlow,
        _blockedApps,
        _focusSessions,
    ) { appsCtrl, metaCtrl, session, blocked, sessions ->
        val blockedSet = blocked.map { it.packageName }.toSet()
        val mergedApps = appsCtrl.apps.map { app ->
            app.copy(isSelected = app.packageName in blockedSet)
        }
        MainUiState(
            isLoadingApps = appsCtrl.loading,
            installedApps = mergedApps,
            searchQuery = appsCtrl.query,
            filterMode = appsCtrl.filter,
            selectedDurationMinutes = metaCtrl.duration,
            permissionStatus = metaCtrl.permission,
            session = session,
            nowEpochMs = metaCtrl.now,
            blockedApps = blocked,
            focusSessions = sessions,
            showOnboarding = metaCtrl.showOnboarding,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            selectedDurationMinutes = _selectedDurationMinutes.value,
            permissionStatus = _permissionStatus.value,
            session = repository.preferences.readSnapshot(),
            showOnboarding = _showOnboarding.value,
        ),
    )

    init {
        loadInstalledApps()
        viewModelScope.launch {
            repository.syncBlockedPackagesToPrefs()
            if (repository.preferences.isSessionRunningRightNow()) {
                FocusMonitorService.start(getApplication())
            } else {
                repository.recordCompletedSessionIfNeeded()
            }
        }
        startTicker()
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowEpochMs.value = now
                val snap = repository.preferences.readSnapshot()
                if (snap.isActive && now >= snap.endEpochMs) {
                    repository.recordCompletedSessionIfNeeded()
                }
                delay(if (snap.isActive) 500L else 2000L)
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            val list = repository.installedAppsRepo.loadLaunchableApps()
            _installedAppsRaw.value = list
            _isLoadingApps.value = false
        }
    }

    fun getAppIcon(packageName: String): Drawable? =
        repository.installedAppsRepo.getAppIcon(packageName)

    fun refreshPermissions() {
        _permissionStatus.value = PermissionHelper.getStatus(getApplication())
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFilterMode(mode: AppFilterMode) {
        _filterMode.value = mode
    }

    fun setDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 480)
        _selectedDurationMinutes.value = clamped
        repository.preferences.setSelectedDurationMinutes(clamped)
    }

    fun toggleApp(app: InstalledAppInfo, selected: Boolean) {
        viewModelScope.launch {
            repository.toggleBlockedApp(app, selected)
        }
    }

    fun clearAllBlockedApps() {
        viewModelScope.launch {
            repository.clearAllBlockedApps()
        }
    }

    fun setSettingsProtection(enabled: Boolean) {
        repository.preferences.setSettingsProtectionEnabled(enabled)
    }

    fun completeOnboarding() {
        repository.preferences.setOnboardingDone(true)
        _showOnboarding.update { false }
    }

    fun startFocusSession() {
        val currentBlocked = _blockedApps.value
        if (currentBlocked.isEmpty()) return
        if (repository.preferences.isSessionRunningRightNow()) return

        val pkgs = currentBlocked.map { it.packageName }.toSet()
        val namesCsv = currentBlocked.take(6).joinToString(", ") { it.appLabel }
        val duration = _selectedDurationMinutes.value.coerceIn(1, 480)
        repository.preferences.startSession(
            durationMinutes = duration,
            blockedPackages = pkgs,
            blockedAppNamesCsv = namesCsv,
        )
        _nowEpochMs.value = System.currentTimeMillis()
        FocusMonitorService.start(getApplication())
    }

    private data class AppsControlTuple(
        val apps: List<InstalledAppInfo>,
        val loading: Boolean,
        val query: String,
        val filter: AppFilterMode,
    )

    private data class MetaControlTuple(
        val duration: Int,
        val permission: PermissionStatus,
        val now: Long,
        val showOnboarding: Boolean,
    )

    class Factory(private val app: FocusLockApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app, app.container.focusRepository) as T
        }
    }
}
