package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val addedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val durationMinutes: Int,
    val blockedAppCount: Int,
    val blockedAppNamesCsv: String,
    val completed: Boolean = true,
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSelected: Boolean = false,
)

data class ActiveSessionSnapshot(
    val isActive: Boolean = false,
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val durationMinutes: Int = 15,
    val blockedPackages: Set<String> = emptySet(),
    val blockedAppNamesCsv: String = "",
    val protectSettings: Boolean = true,
    val sessionRecorded: Boolean = false,
) {
    fun remainingMillis(nowEpochMs: Long = System.currentTimeMillis()): Long {
        if (!isActive) return 0L
        return (endEpochMs - nowEpochMs).coerceAtLeast(0L)
    }

    fun progress(nowEpochMs: Long = System.currentTimeMillis()): Float {
        if (!isActive) return 0f
        val total = (endEpochMs - startEpochMs).coerceAtLeast(1L).toFloat()
        val elapsed = (nowEpochMs - startEpochMs).coerceIn(0L, total.toLong()).toFloat()
        return (elapsed / total).coerceIn(0f, 1f)
    }
}
