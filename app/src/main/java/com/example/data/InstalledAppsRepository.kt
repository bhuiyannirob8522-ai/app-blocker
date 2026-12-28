package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.telecom.TelecomManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconCache = mutableMapOf<String, Drawable?>()

    private fun getEssentialPackages(): Set<String> {
        val essentials = mutableSetOf(
            context.packageName,
            "com.android.systemui",
            "com.android.settings",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.server.telecom",
            "com.android.phone",
            "com.android.emergency",
            "com.google.android.gms",
        )
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val homeResolve = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            homeResolve?.activityInfo?.packageName?.let { essentials.add(it) }
        } catch (_: Exception) {
        }
        try {
            val telecom = context.getSystemService(TelecomManager::class.java)
            telecom?.defaultDialerPackage?.let { essentials.add(it) }
        } catch (_: Exception) {
        }
        return essentials
    }

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val essentials = getEssentialPackages()
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val seen = mutableSetOf<String>()
        val result = mutableListOf<InstalledAppInfo>()
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg in essentials || !seen.add(pkg)) continue
            val label = try {
                info.loadLabel(pm).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg
            }
            result.add(InstalledAppInfo(packageName = pkg, label = label))
        }
        result.sortedBy { it.label.lowercase() }
    }

    fun getAppLabel(packageName: String): String {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString().ifBlank { packageName }
        } catch (_: Exception) {
            packageName
        }
    }

    fun getAppIcon(packageName: String): Drawable? {
        return synchronized(iconCache) {
            if (iconCache.containsKey(packageName)) {
                iconCache[packageName]
            } else {
                val drawable = try {
                    pm.getApplicationIcon(packageName)
                } catch (_: Exception) {
                    null
                }
                iconCache[packageName] = drawable
                drawable
            }
        }
    }
}
