package com.example.blocking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.FocusPreferences

class FocusBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val prefs = FocusPreferences(context)
            if (prefs.isSessionRunningRightNow()) {
                FocusMonitorService.start(context)
            }
        }
    }
}
