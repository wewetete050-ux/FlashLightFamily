
package com.flashlightfamily

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class TorchService : Service() {

    companion object {
        const val ACTION_TURN_ON = "TORCH_TURN_ON"
        const val ACTION_TURN_OFF = "TORCH_TURN_OFF"
        const val ACTION_START_BLINK = "TORCH_START_BLINK"
        const val ACTION_STOP_BLINK = "TORCH_STOP_BLINK"

        private const val CHANNEL_ID = "flashlight_family_torch"
        private const val NOTIFICATION_ID = 1001
    }

    private lateinit var cameraManager: CameraManager
    private var cameraId: String? = null
    private val handler = Handler(Looper.getMainLooper())
    private var torchOn = false
    private var blinking = false
    private var blinkInterval = 400

    private val blinkRunnable = object : Runnable {
        override fun run() {
            if (!blinking) return

            setTorch(!torchOn)
            handler.postDelayed(this, blinkInterval.toLong())
        }
    }

    override fun onCreate() {
        super.onCreate()

        cameraManager =
            getSystemService(Context.CAMERA_SERVICE) as CameraManager

        cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(
                    android.hardware.camera2.CameraCharacteristics
                        .FLASH_INFO_AVAILABLE
                ) == true
        }

        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        try {
            startTorchForeground()
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_TURN_ON -> {
                stopBlinking()
                setTorch(true)
            }

            ACTION_TURN_OFF -> {
                stopBlinking()
                setTorch(false)
                stopForeground(true)
                stopSelf()
            }

            ACTION_START_BLINK -> {
                blinkInterval = intent
                    .getIntExtra("interval", 400)
                    .coerceIn(200, 800)

                startBlinking()
            }

            ACTION_STOP_BLINK -> {
                stopBlinking()
                setTorch(false)
            }
        }

        return START_NOT_STICKY
    }

    private fun startTorchForeground() {
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            Notification.Builder(this)
        }
            .setContentTitle("FlashlightFamily")
            .setContentText("Layanan kontrol senter sedang aktif")
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "FlashlightFamily Torch",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    private fun setTorch(enabled: Boolean) {
        val id = cameraId ?: return

        try {
            cameraManager.setTorchMode(id, enabled)
            torchOn = enabled
        } catch (_: Exception) {
            torchOn = false
        }
    }

    private fun startBlinking() {
        stopBlinking()
        blinking = true
        setTorch(true)
        handler.postDelayed(blinkRunnable, blinkInterval.toLong())
    }

    private fun stopBlinking() {
        blinking = false
        handler.removeCallbacks(blinkRunnable)
    }

    override fun onDestroy() {
        stopBlinking()
        setTorch(false)
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
