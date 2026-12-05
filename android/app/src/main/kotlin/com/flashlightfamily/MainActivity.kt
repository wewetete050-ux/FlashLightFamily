
package com.flashlightfamily

import android.content.Intent
import android.os.Build
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {

    private val channelName = "com.flashlightfamily/torch"

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            channelName
        ).setMethodCallHandler { call, result ->

            val action = when (call.method) {
                "turnOn" -> TorchService.ACTION_TURN_ON
                "turnOff" -> TorchService.ACTION_TURN_OFF
                "startBlink" -> TorchService.ACTION_START_BLINK
                "stopBlink" -> TorchService.ACTION_STOP_BLINK
                else -> {
                    result.notImplemented()
                    return@setMethodCallHandler
                }
            }

            val intent = Intent(this, TorchService::class.java).apply {
                this.action = action

                if (call.method == "startBlink") {
                    val interval = call.argument<Int>("interval") ?: 400
                    putExtra("interval", interval.coerceIn(200, 800))
                }
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }

                result.success(true)
            } catch (e: Exception) {
                result.error("TORCH_ERROR", e.message, null)
            }
        }
    }
}
