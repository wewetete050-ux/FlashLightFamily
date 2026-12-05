package com.flashlightfamily

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.eclipse.paho.android.service.MqttAndroidClient
import org.eclipse.paho.client.mqttv3.*
import org.json.JSONObject
import java.util.UUID

object MqttManager {
    private const val SERVER = "wss://broker.hivemq.com:8884/mqtt"
    private var client: MqttAndroidClient? = null
    private var room = ""
    private var kidId = ""
    private var kidName = ""
    private var parentName = ""
    private var isKid = false
    private var listener: ((JSONObject) -> Unit)? = null
    private val handler = Handler(Looper.getMainLooper())
    private val heartbeat = object : Runnable {
        override fun run() {
            if (isKid && client?.isConnected == true) {
                publish(JSONObject().put("type", "heartbeat").put("kidId", kidId)
                    .put("kidName", kidName).put("ts", System.currentTimeMillis()))
            }
            handler.postDelayed(this, 15_000)
        }
    }

    fun connect(context: Context, roomCode: String, kid: Boolean, name: String, onMessage: (JSONObject) -> Unit, onStatus: (Boolean, String) -> Unit) {
        room = roomCode.trim().uppercase()
        isKid = kid
        listener = onMessage
        if (kid) { kidName = name; kidId = Preferences.get(context, "kid_id").ifBlank { UUID.randomUUID().toString() }.also { Preferences.put(context, "kid_id", it) } }
        else parentName = name
        val c = MqttAndroidClient(context.applicationContext, SERVER, "FlashlightFamily-${UUID.randomUUID()}")
        client = c
        c.setCallback(object : MqttCallback {
            override fun connectionLost(cause: Throwable?) { onStatus(false, cause?.message ?: "Koneksi terputus") }
            override fun messageArrived(topic: String?, message: MqttMessage?) {
                val json = runCatching { JSONObject(message?.toString() ?: "{}") }.getOrNull() ?: return
                if (isKid && json.optString("type") == "cmd") {
                    val target = json.optString("target")
                    if (target.isBlank() || target == kidId || target == "all") listener?.invoke(json)
                } else if (!isKid && (json.optString("type") == "heartbeat" || json.optString("type") == "camera_result")) listener?.invoke(json)
            }
            override fun deliveryComplete(token: IMqttDeliveryToken?) {}
        })
        val options = MqttConnectOptions().apply { isAutomaticReconnect = true; isCleanSession = true; connectionTimeout = 20; keepAliveInterval = 30 }
        c.connect(options, null, object : IMqttActionListener {
            override fun onSuccess(token: IMqttToken?) {
                c.subscribe("fl/$room/msg", 1)
                onStatus(true, "Terhubung")
                if (kid) { handler.removeCallbacks(heartbeat); handler.post(heartbeat) }
            }
            override fun onFailure(token: IMqttToken?, exception: Throwable?) { onStatus(false, exception?.message ?: "Gagal terhubung") }
        })
    }

    fun send(action: String, target: String, parent: String, extras: JSONObject = JSONObject()) {
        val payload = JSONObject().put("type", "cmd").put("action", action).put("target", target).put("by", parent)
        val keys = extras.keys(); while (keys.hasNext()) { val key = keys.next(); payload.put(key, extras.get(key)) }
        publish(payload)
    }
    fun publish(json: JSONObject) {
        val c = client ?: return
        if (!c.isConnected || room.isBlank()) return
        runCatching { c.publish("fl/$room/msg", json.toString().toByteArray(), 1, false) }
    }
    fun disconnect() { handler.removeCallbacks(heartbeat); runCatching { client?.disconnect() }; client = null }
}

object Preferences {
    private const val FILE = "flashlight_family"
    fun get(context: Context, key: String, default: String = ""): String = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(key, default) ?: default
    fun put(context: Context, key: String, value: String) { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(key, value).apply() }
}
