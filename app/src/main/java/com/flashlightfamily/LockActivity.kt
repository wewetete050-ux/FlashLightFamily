package com.flashlightfamily

import android.content.*
import android.app.admin.DevicePolicyManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class LockActivity : ComponentActivity() {
    private val unlockReceiver = object : BroadcastReceiver() { override fun onReceive(context: Context?, intent: Intent?) { finish() } }
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (4 or 1024 or 4096 or 512 or 2)
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(unlockReceiver, IntentFilter(ACTION_REMOTE_UNLOCK), RECEIVER_NOT_EXPORTED) else registerReceiver(unlockReceiver, IntentFilter(ACTION_REMOTE_UNLOCK))
        val dpm = getSystemService(DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
        val admin = ComponentName(this, FamilyDeviceAdminReceiver::class.java)
        if (dpm.isDeviceOwnerApp(packageName)) runCatching {
            dpm.setLockTaskPackages(admin, arrayOf(packageName))
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                // LOCK_TASK_FEATURE_NONE hides Home/Overview, notifications and Global Actions UI.
                // This does not block hardware-level forced reboot combinations.
                dpm.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_NONE)
            }
            startLockTask()
        }
        setContent {
            var entered by remember { mutableStateOf("") }; var attempts by remember { mutableIntStateOf(0) }; var lockedUntil by remember { mutableLongStateOf(0L) }; var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            val parentName = Preferences.get(this, "lock_by").trim(); val title = if (parentName.isBlank()) "LAYAR DIKUNCI" else "LAYAR DIKUNCI OLEH $parentName"
            val custom = Preferences.get(this, "lock_text").take(200)
            val hash = Preferences.get(this, "lock_hash"); val salt = Preferences.get(this, "lock_salt")
            BackHandler(enabled = true) { }
            LaunchedEffect(lockedUntil) { while (lockedUntil > System.currentTimeMillis()) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(250) } }
            MaterialTheme {
                Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101827), Color(0xFF05080F)))).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("🔒", fontSize = 68.sp)
                    Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                    if (custom.isNotBlank()) Text(custom, Modifier.padding(top = 24.dp).fillMaxWidth().background(Color(0xFF352A12), MaterialTheme.shapes.large).padding(16.dp), color = Color(0xFFFFC857), fontSize = 21.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    Row(Modifier.padding(vertical = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(8) { i -> Box(Modifier.size(13.dp).background(if (i < entered.length) Color.White else Color.DarkGray, CircleShape)) } }
                    if (lockedUntil > now) Text("Coba lagi dalam ${((lockedUntil - now) / 1000).coerceAtLeast(0)} detik", color = Color.Yellow)
                    else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val keys = listOf("1","2","3","4","5","6","7","8","9","C","0","X")
                        keys.chunked(3).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { key -> Button(onClick = { when(key) { "C" -> entered = ""; "X" -> { if (entered.length >= 4) { if (MainActivity.sha256(entered + salt) == hash && hash.isNotBlank()) { finish() } else { attempts++; entered = ""; if (attempts >= 3) { attempts = 0; lockedUntil = System.currentTimeMillis() + 30_000 } } } }; else -> if (entered.length < 8) entered += key } }, modifier = Modifier.size(78.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26364D))) { Text(key, fontSize = 22.sp) } } } }
                        Text("Tekan X untuk memeriksa PIN", color = Color.LightGray, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }
    override fun onDestroy() {
        runCatching { unregisterReceiver(unlockReceiver) }
        // Called only as the PIN/remote-unlock flow closes the lock Activity.
        runCatching { stopLockTask() }
        super.onDestroy()
    }
    companion object {
        const val ACTION_REMOTE_UNLOCK = "com.flashlightfamily.REMOTE_UNLOCK"
        fun showLockNotification(context: Context) {
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(android.app.NotificationChannel("family_lock", "Layar terkunci", android.app.NotificationManager.IMPORTANCE_HIGH))
            val open = Intent(context, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi = android.app.PendingIntent.getActivity(context, 42, open, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
            val n = androidx.core.app.NotificationCompat.Builder(context, "family_lock").setSmallIcon(R.drawable.ic_notification).setContentTitle("FlashlightFamily · Layar dikunci").setContentText("Ketuk untuk membuka layar PIN keluarga").setPriority(androidx.core.app.NotificationCompat.PRIORITY_MAX).setContentIntent(pi).setAutoCancel(true).build()
            nm.notify(43, n)
        }
    }
}
