package com.flashlightfamily

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restores the family's MQTT connection after reboot when the user previously
 * connected this device. Android may still defer/stop background work.
 * It intentionally does NOT auto-open the lock screen or start the camera/torch
 * from boot: Android 14+ restricts camera foreground-service starts from background.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val role = Preferences.get(context, "role")
        val name = Preferences.get(context, "name")
        val room = Preferences.get(context, "room")
        if (role.isBlank() || name.isBlank() || room.isBlank()) return
        MqttManager.connect(
            context.applicationContext,
            room,
            role == "kid",
            name,
            onMessage = { message ->
                // The user is notified in-app on next launch; remote commands are not
                // automatically executed during boot before the device is unlocked.
                Preferences.put(context, "boot_pending_message", message.toString())
            },
            onStatus = { connected, status ->
                Preferences.put(context, "boot_mqtt_status", if (connected) "connected" else status)
            }
        )
    }
}
