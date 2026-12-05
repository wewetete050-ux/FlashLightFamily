package com.flashlightfamily

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class FamilyDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) { super.onEnabled(context, intent); Preferences.put(context, "admin_enabled", "true") }
    override fun onDisabled(context: Context, intent: Intent) { super.onDisabled(context, intent); Preferences.put(context, "admin_enabled", "false") }
}
