package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Synchronous local SharedPreferences backing fast reads from AccessibilityService,
 * ForegroundService, and BroadcastReceivers without risking main-thread DB latency.
 */
class FocusPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _sessionFlow = MutableStateFlow(readSnapshot())
    val sessionFlow: StateFlow<ActiveSessionSnapshot> = _sessionFlow.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _sessionFlow.value = readSnapshot()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun readSnapshot(): ActiveSessionSnapshot {
        val active = prefs.getBoolean(KEY_ACTIVE, false)
        val start = prefs.getLong(KEY_START_MS, 0L)
        val end = prefs.getLong(KEY_END_MS, 0L)
        val duration = prefs.getInt(KEY_DURATION_MIN, 15)
        val blocked = prefs.getStringSet(KEY_BLOCKED_PACKAGES, emptySet())?.toSet() ?: emptySet()
        val namesCsv = prefs.getString(KEY_BLOCKED_NAMES_CSV, "") ?: ""
        val protectSettings = prefs.getBoolean(KEY_PROTECT_SETTINGS, true)
        val recorded = prefs.getBoolean(KEY_SESSION_RECORDED, false)
        return ActiveSessionSnapshot(
            isActive = active,
            startEpochMs = start,
            endEpochMs = end,
            durationMinutes = duration,
            blockedPackages = blocked,
            blockedAppNamesCsv = namesCsv,
            protectSettings = protectSettings,
            sessionRecorded = recorded,
        )
    }

    fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
    }

    fun getSelectedDurationMinutes(): Int = prefs.getInt(KEY_SELECTED_DURATION_MIN, 15)

    fun setSelectedDurationMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_SELECTED_DURATION_MIN, minutes.coerceIn(1, 480)).apply()
    }

    fun isSettingsProtectionEnabled(): Boolean = prefs.getBoolean(KEY_PROTECT_SETTINGS, true)

    fun setSettingsProtectionEnabled(enabled: Boolean) {
        if (readSnapshot().isActive && System.currentTimeMillis() < readSnapshot().endEpochMs) {
            return // Cannot disable protection during an active timer
        }
        prefs.edit().putBoolean(KEY_PROTECT_SETTINGS, enabled).apply()
        _sessionFlow.value = readSnapshot()
    }

    fun updateBlockedPackages(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_BLOCKED_PACKAGES, packages.toSet()).apply()
        _sessionFlow.value = readSnapshot()
    }

    fun startSession(
        durationMinutes: Int,
        blockedPackages: Set<String>,
        blockedAppNamesCsv: String,
    ): ActiveSessionSnapshot {
        val now = System.currentTimeMillis()
        val end = now + durationMinutes.toLong() * 60_000L
        prefs.edit()
            .putBoolean(KEY_ACTIVE, true)
            .putLong(KEY_START_MS, now)
            .putLong(KEY_END_MS, end)
            .putInt(KEY_DURATION_MIN, durationMinutes)
            .putInt(KEY_SELECTED_DURATION_MIN, durationMinutes)
            .putStringSet(KEY_BLOCKED_PACKAGES, blockedPackages.toSet())
            .putString(KEY_BLOCKED_NAMES_CSV, blockedAppNamesCsv)
            .putBoolean(KEY_SESSION_RECORDED, false)
            .commit()
        return readSnapshot().also { _sessionFlow.value = it }
    }

    fun markSessionExpiredAndClear(): ActiveSessionSnapshot? {
        val current = readSnapshot()
        if (!current.isActive) return null
        val shouldRecord = !current.sessionRecorded
        prefs.edit()
            .putBoolean(KEY_ACTIVE, false)
            .putBoolean(KEY_SESSION_RECORDED, true)
            .commit()
        _sessionFlow.value = readSnapshot()
        return if (shouldRecord) current else null
    }

    fun isPackageBlockedRightNow(packageName: String): Boolean {
        val snap = readSnapshot()
        if (!snap.isActive) return false
        if (System.currentTimeMillis() >= snap.endEpochMs) return false
        return snap.blockedPackages.contains(packageName)
    }

    fun isSessionRunningRightNow(): Boolean {
        val snap = readSnapshot()
        return snap.isActive && System.currentTimeMillis() < snap.endEpochMs
    }

    companion object {
        private const val PREFS_NAME = "focuslock_prefs"
        private const val KEY_ACTIVE = "session_active"
        private const val KEY_START_MS = "session_start_ms"
        private const val KEY_END_MS = "session_end_ms"
        private const val KEY_DURATION_MIN = "session_duration_min"
        private const val KEY_SELECTED_DURATION_MIN = "selected_duration_min"
        private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
        private const val KEY_BLOCKED_NAMES_CSV = "blocked_names_csv"
        private const val KEY_PROTECT_SETTINGS = "protect_settings"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_SESSION_RECORDED = "session_recorded"
    }
}
