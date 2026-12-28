package com.example.blocking

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.data.FocusPreferences

class FocusDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val prefs = FocusPreferences(context)
        return if (prefs.isSessionRunningRightNow()) {
            context.getString(R.string.device_admin_disable_warning_active)
        } else {
            context.getString(R.string.device_admin_disable_warning_idle)
        }
    }
}
