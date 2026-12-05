package com.flashlightfamily

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.security.MessageDigest

class MainActivity : ComponentActivity() {
    private var pendingTorchAction: String = "ON"
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) TorchService.start(this, pendingTorchAction)
    }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLogger.install(this)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            var comicMode by remember { mutableStateOf(Preferences.get(this@MainActivity, "ui_mode") == "comic") }
            FamilyTheme(comicMode) {
                Box(Modifier.fillMaxSize().then(if (comicMode) Modifier.border(5.dp, Color.Black, RectangleShape) else Modifier)) {
                    FamilyBackdrop(comicMode, Modifier.fillMaxSize())
                var connected by remember { mutableStateOf(false) }
                var status by remember { mutableStateOf("Belum terhubung") }
                var role by remember { mutableStateOf(Preferences.get(this@MainActivity, "role")) }
                var name by remember { mutableStateOf(Preferences.get(this@MainActivity, "name")) }
                var room by remember { mutableStateOf(Preferences.get(this@MainActivity, "room")) }
                var kids by remember { mutableStateOf(mapOf<String, String>()) }
                var latestPhoto by remember { mutableStateOf("") }
                var logs by remember { mutableStateOf(listOf<String>()) }
                fun log(s: String) { logs = (listOf("${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}  $s") + logs).take(80) }
                fun connect(r: String, n: String, kid: Boolean) {
                    role = if (kid) "kid" else "parent"; name = n; room = r
                    Preferences.put(this@MainActivity, "role", role); Preferences.put(this@MainActivity, "name", n); Preferences.put(this@MainActivity, "room", r)
                    MqttManager.connect(this@MainActivity, r, kid, n, { msg ->
                        runOnUiThread {
                            if (kid) handleKidCommand(msg, n) { log(it) }
                            else if (msg.optString("type") == "heartbeat") { val id = msg.optString("kidId"); kids = kids + (id to "${msg.optString("kidName", "Anak")}|${System.currentTimeMillis()}"); }
                            else if (msg.optString("type") == "camera_result") {
                                if (msg.optString("imageBase64").isNotBlank()) latestPhoto = msg.optString("imageBase64")
                                log("Hasil foto: ${msg.optString("result")}")
                            }
                        }
                    }, { ok, s -> runOnUiThread { connected = ok; status = s; log(s) } })
                }
                when {
                    role.isBlank() || name.isBlank() -> SetupScreen { r, n, kid -> connect(r, n, kid) }
                    role == "kid" -> KidScreen(name, room, connected, status, logs,
                        onReconnect = { connect(room, name, true) }, onTorch = { action ->
                            pendingTorchAction = action
                            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) TorchService.start(this@MainActivity, action)
                            else cameraPermission.launch(Manifest.permission.CAMERA)
                        },
                        onAdmin = { requestAdmin() }, onRename = { name = it; Preferences.put(this@MainActivity, "name", it) }, onSettings = { SettingsDialog(name, onSave = { name = it; Preferences.put(this@MainActivity, "name", it) }) })
                    else -> ParentScreen(name, room, connected, status, kids, logs, latestPhoto,
                        onConnect = { connect(room, name, false) }, onCommand = { target, action, extras -> MqttManager.send(action, target, name, extras); log("$action → $target") },
                        onRename = { name = it; Preferences.put(this@MainActivity, "name", it) }, onSettings = { SettingsDialog(name, onSave = { name = it; Preferences.put(this@MainActivity, "name", it) }) })
                }
                    ModeSwitch(comicMode, onToggle = {
                        comicMode = !comicMode
                        Preferences.put(this@MainActivity, "ui_mode", if (comicMode) "comic" else "normal")
                    }, modifier = Modifier.align(Alignment.TopEnd))
                }
            }
        }
    }
    private fun requestAdmin() { val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(this, FamilyDeviceAdminReceiver::class.java)).putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Izinkan FlashlightFamily menggunakan penguncian perangkat sesuai kesepakatan keluarga."); startActivity(intent) }
    private fun handleKidCommand(msg: JSONObject, kidName: String, log: (String) -> Unit) {
        when (msg.optString("action")) {
            "flash_on" -> TorchService.start(this, "ON")
            "flash_off" -> TorchService.start(this, "OFF")
            "blink" -> TorchService.start(this, "BLINK", msg.optLong("speed", 400L))
            "blink_stop" -> TorchService.start(this, "STOP")
            "lock" -> {
                val pinHash = msg.optString("pinHash")
                val salt = msg.optString("pinSalt")
                if (pinHash.isNotBlank() && salt.isNotBlank()) {
                    Preferences.put(this, "lock_hash", pinHash); Preferences.put(this, "lock_salt", salt)
                }
                Preferences.put(this, "lock_by", msg.optString("by"))
                Preferences.put(this, "lock_text", msg.optString("text").take(200))
                LockActivity.showLockNotification(this)
            }
            "unlock" -> { sendBroadcast(Intent(LockActivity.ACTION_REMOTE_UNLOCK).setPackage(packageName)) }
            "reminder" -> { Preferences.put(this, "reminder_text", msg.optString("text").take(200)); ReminderActivity.showReminder(this) }
            "minta_foto" -> CameraRequestActivity.showConsent(this, msg.optString("camera", "back"))
        }
        log("Perintah diterima: ${msg.optString("action")}")
    }
    companion object { fun sha256(value: String): String = MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) } }
}
