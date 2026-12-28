package com.example.blocking

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.FocusLockApplication
import com.example.data.FocusPreferences

class FocusAccessibilityService : AccessibilityService() {
    private lateinit var preferences: FocusPreferences
    private var lastBlockLaunchElapsedMs: Long = 0L

    private val protectedSettingsPackages = setOf(
        "com.android.settings",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.securitycenter",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        preferences = (application as FocusLockApplication).container.preferences
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::preferences.isInitialized) {
            preferences = FocusPreferences(this)
        }

        val snapshot = preferences.readSnapshot()
        if (!snapshot.isActive) return
        val nowEpoch = System.currentTimeMillis()
        if (nowEpoch >= snapshot.endEpochMs) {
            return
        }

        val packageName = event.packageName?.toString() ?: return
        if (packageName == this.packageName) return

        // 1. Direct blocked app interception
        if (snapshot.blockedPackages.contains(packageName)) {
            launchBlockOverlay(blockedPackage = packageName, isSettingsBlock = false)
            return
        }

        // 2. Anti-tamper settings protection: block force-stop / uninstall / disabling FocusLock
        if (snapshot.protectSettings && packageName in protectedSettingsPackages) {
            if (isTargetingFocusLock(event)) {
                launchBlockOverlay(blockedPackage = packageName, isSettingsBlock = true)
            }
        }
    }

    private fun isTargetingFocusLock(event: AccessibilityEvent): Boolean {
        val className = event.className?.toString().orEmpty()
        val isSensitiveScreen =
            className.contains("Uninstall", ignoreCase = true) ||
                className.contains("DeviceAdmin", ignoreCase = true) ||
                className.contains("Accessibility", ignoreCase = true) ||
                className.contains("InstalledAppDetails", ignoreCase = true) ||
                className.contains("AppInfo", ignoreCase = true)

        val eventText = event.text.joinToString(" ")
        if (eventText.contains("FocusLock", ignoreCase = true)) {
            return true
        }

        val root = try {
            rootInActiveWindow
        } catch (_: Exception) {
            null
        } ?: return false

        return try {
            if (!isSensitiveScreen && !hasAnySensitiveLabel(root)) {
                false
            } else {
                containsFocusLockText(root, depth = 0)
            }
        } finally {
            @Suppress("DEPRECATION")
            try {
                root.recycle()
            } catch (_: Exception) {
            }
        }
    }

    private fun hasAnySensitiveLabel(node: AccessibilityNodeInfo): Boolean {
        val matches = listOf("Uninstall", "Force stop", "Deactivate", "আনইনস্টল", "ফোর্স স্টপ", "বন্ধ করুন")
        for (term in matches) {
            val found = node.findAccessibilityNodeInfosByText(term)
            if (!found.isNullOrEmpty()) return true
        }
        return false
    }

    private fun containsFocusLockText(node: AccessibilityNodeInfo?, depth: Int): Boolean {
        if (node == null || depth > 4) return false
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        if (text.contains("FocusLock", ignoreCase = true) ||
            desc.contains("FocusLock", ignoreCase = true) ||
            text.contains(this.packageName, ignoreCase = true)
        ) {
            return true
        }
        val found = node.findAccessibilityNodeInfosByText("FocusLock")
        return !found.isNullOrEmpty()
    }

    private fun launchBlockOverlay(blockedPackage: String, isSettingsBlock: Boolean) {
        val nowElapsed = SystemClock.elapsedRealtime()
        if (nowElapsed - lastBlockLaunchElapsedMs < 550L) return
        lastBlockLaunchElapsedMs = nowElapsed

        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            putExtra(BlockOverlayActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
            putExtra(BlockOverlayActivity.EXTRA_IS_SETTINGS_BLOCK, isSettingsBlock)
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

    override fun onInterrupt() {
        // No-op
    }
}
