package com.flashlightfamily

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.*
import androidx.core.app.NotificationCompat

class TorchService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var cameraId: String? = null
    private var blinkOn = false
    private var enabled = false
    private var speed = 400L
    private val blinkTask = object : Runnable {
        override fun run() {
            if (!enabled) return
            blinkOn = !blinkOn
            setTorch(blinkOn)
            handler.postDelayed(this, speed)
        }
    }
    override fun onCreate() { super.onCreate(); createChannel(); startForeground(42, notification("Senter siap")) }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ON" -> { stopBlink(); enabled = true; setTorch(true); update("Senter menyala") }
            "OFF" -> { stopBlink(); enabled = false; setTorch(false); update("Senter mati") }
            "BLINK" -> { speed = intent.getLongExtra("speed", 400L).coerceIn(200L, 800L); enabled = true; handler.removeCallbacks(blinkTask); blinkOn = false; handler.post(blinkTask); update("Blink aktif · ${speed}ms") }
            "STOP" -> { stopBlink(); enabled = false; setTorch(false); update("Blink berhenti") }
        }
        return START_STICKY
    }
    private fun stopBlink() { handler.removeCallbacks(blinkTask); blinkOn = false }
    private fun setTorch(on: Boolean) { runCatching { val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager; if (cameraId == null) cameraId = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }; cameraId?.let { cm.setTorchMode(it, on) } } }
    private fun createChannel() { if (Build.VERSION.SDK_INT >= 26) { val nm = getSystemService(NotificationManager::class.java); nm.createNotificationChannel(NotificationChannel("torch", "Status senter", NotificationManager.IMPORTANCE_LOW)) } }
    private fun notification(text: String) = NotificationCompat.Builder(this, "torch").setSmallIcon(R.drawable.ic_notification).setContentTitle("FlashlightFamily").setContentText(text).setOngoing(true).build()
    private fun update(text: String) { getSystemService(NotificationManager::class.java).notify(42, notification(text)) }
    override fun onDestroy() { stopBlink(); setTorch(false); super.onDestroy() }
    override fun onBind(intent: Intent?) = null
    companion object { fun start(context: Context, action: String, speed: Long = 400L) { val i = Intent(context, TorchService::class.java).setAction(action).putExtra("speed", speed); if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i) } }
}
