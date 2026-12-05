package com.flashlightfamily

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraRequestActivity : ComponentActivity() {
    private var cameraChoice = "back"
    private var approved = false
    private var previewView: PreviewView? = null
    private var imageCapture: ImageCapture? = null
    private lateinit var executor: ExecutorService
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) bindCamera() else finish() }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); cameraChoice = intent.getStringExtra("camera") ?: "back"; approved = intent.getBooleanExtra("approved", false); executor = Executors.newSingleThreadExecutor()
        if (approved && ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.CAMERA)
        setContent { MaterialTheme {
            var accepted by remember { mutableStateOf(approved) }; var captured by remember { mutableStateOf(false) }
            if (!accepted) Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("Permintaan foto", style = MaterialTheme.typography.headlineMedium)
                Text("Orang tua meminta foto menggunakan kamera ${if (cameraChoice == "front") "depan" else "belakang"}. Kamera hanya aktif setelah kamu mengizinkan.", Modifier.padding(vertical = 16.dp))
                Button(onClick = { accepted = true; approved = true; if (ContextCompat.checkSelfPermission(this@CameraRequestActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) bindCamera() else permission.launch(Manifest.permission.CAMERA) }) { Text("IZINKAN") }
                OutlinedButton(onClick = { MqttManager.publish(JSONObject().put("type", "camera_result").put("result", "denied")); finish() }) { Text("TOLAK") }
            } else Column(Modifier.fillMaxSize().padding(12.dp)) {
                Text("Kamera aktif - diminta orang tua", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                AndroidView(factory = { PreviewView(it).also { v -> previewView = v; if (approved && ContextCompat.checkSelfPermission(this@CameraRequestActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) bindCamera() } }, modifier = Modifier.weight(1f).fillMaxWidth())
                Button(onClick = { capturePhoto { captured = true } }, enabled = !captured, modifier = Modifier.fillMaxWidth()) { Text(if (captured) "Foto dikirim" else "Ambil dan kirim foto") }
                OutlinedButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) { Text("Tutup kamera") }
            }
        } } }
    private fun bindCamera() {
        val view = previewView ?: return
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({ runCatching {
            val provider = future.get(); val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
            imageCapture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
            val selector = if (cameraChoice == "front") CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            provider.unbindAll(); provider.bindToLifecycle(this, selector, preview, imageCapture)
            showActiveNotification()
        } }, ContextCompat.getMainExecutor(this))
    }
    private fun capturePhoto(done: () -> Unit) {
        val capture = imageCapture ?: return
        val file = File(cacheDir, "family-${System.currentTimeMillis()}.jpg")
        capture.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(), executor, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                // Gambar dikirim melalui MQTT hanya jika ukurannya kecil; broker publik tidak cocok untuk foto pribadi.
                val bytes = file.readBytes()
                if (bytes.size < 180_000) MqttManager.publish(JSONObject().put("type", "camera_result").put("result", "captured").put("imageBase64", android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)))
                else MqttManager.publish(JSONObject().put("type", "camera_result").put("result", "captured_file_too_large"))
                runOnUiThread(done)
            }
            override fun onError(exception: ImageCaptureException) { MqttManager.publish(JSONObject().put("type", "camera_result").put("result", "error")); runOnUiThread { done() } }
        })
    }
    private fun showActiveNotification() { val nm = getSystemService(NotificationManager::class.java); if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("camera_request", "Permintaan kamera", NotificationManager.IMPORTANCE_HIGH)); nm.notify(77, NotificationCompat.Builder(this, "camera_request").setSmallIcon(R.drawable.ic_notification).setContentTitle("Kamera aktif").setContentText("Kamera aktif - diminta orang tua").setPriority(NotificationCompat.PRIORITY_HIGH).build()) }
    override fun onDestroy() { runCatching { ProcessCameraProvider.getInstance(this).get().unbindAll() }; if (::executor.isInitialized) executor.shutdown(); super.onDestroy() }
    companion object { fun showConsent(context: Context, camera: String) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("camera_consent", "Persetujuan kamera", NotificationManager.IMPORTANCE_HIGH))
            val allow = Intent(context, CameraRequestActivity::class.java).putExtra("camera", camera).putExtra("approved", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val allowPi = PendingIntent.getActivity(context, 78, allow, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val deny = PendingIntent.getBroadcast(context, 79, Intent(context, CameraConsentReceiver::class.java).setAction("com.flashlightfamily.CAMERA_DENY"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(context, "camera_consent").setSmallIcon(R.drawable.ic_notification).setContentTitle("Orang tua minta foto. Izinkan?").setContentText("Kamera ${if (camera == "front") "depan" else "belakang"} hanya aktif setelah kamu memilih IZINKAN.").setPriority(NotificationCompat.PRIORITY_MAX).setAutoCancel(true).addAction(0, "IZINKAN", allowPi).addAction(0, "TOLAK", deny).build()
            nm.notify(78, notification)
        } }
}


class CameraConsentReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == "com.flashlightfamily.CAMERA_DENY") {
            MqttManager.publish(JSONObject().put("type", "camera_result").put("result", "denied"))
            context.getSystemService(NotificationManager::class.java).cancel(78)
        }
    }
}
