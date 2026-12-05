package com.flashlightfamily

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import kotlinx.coroutines.delay

@Composable fun ParentScreen(name: String, room: String, connected: Boolean, status: String, kids: Map<String, String>, logs: List<String>, photoBase64: String, onConnect: () -> Unit, onCommand: (String, String, JSONObject) -> Unit, onRename: (String) -> Unit, onSettings: @Composable () -> Unit) {
    var speed by remember { mutableLongStateOf(400L) }
    var camera by remember { mutableStateOf("back") }
    var lockTarget by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("1234") }
    var message by remember { mutableStateOf("") }
    var renameOpen by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf(name) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(5_000) } }
    val photoBitmap = remember(photoBase64) {
        runCatching {
            if (photoBase64.isBlank()) null else {
                val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Dashboard · $name", style = MaterialTheme.typography.titleLarge); TextButton({ renameOpen = true }) { Text("Settings") } }
        Text("Room: $room · $status")
        Button(onClick = onConnect, modifier = Modifier.fillMaxWidth()) { Text(if (connected) "Terhubung" else "Hubungkan MQTT") }
        Text("Kecepatan blink")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { FilterChip(speed == 200L, { speed = 200L }, label = { Text("Cepat") }); FilterChip(speed == 400L, { speed = 400L }, label = { Text("Normal") }); FilterChip(speed == 800L, { speed = 800L }, label = { Text("Lambat") }) }
        Text("Anak (${kids.size})", style = MaterialTheme.typography.titleMedium)
        LazyColumn(Modifier.weight(1f)) {
            items(kids.entries.toList()) { entry ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).border(if (MaterialTheme.shapes.medium == RectangleShape) 4.dp else 0.dp, Color.Black, RectangleShape)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val fields = entry.value.split("|")
                        val kidName = fields.firstOrNull().orEmpty().ifBlank { "Anak" }
                        val seenAt = fields.getOrNull(1)?.toLongOrNull() ?: 0L
                        val online = now - seenAt < 45_000L
                        Text(kidName, style = MaterialTheme.typography.titleMedium)
                        Text("ID: ${entry.key.take(8)} · ${if (online) "Online" else "Offline"}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(onClick = { onCommand(entry.key, "flash_on", JSONObject()) }) { Text("ON") }
                            Button(onClick = { onCommand(entry.key, "flash_off", JSONObject()) }) { Text("OFF") }
                            Button(onClick = { onCommand(entry.key, "blink", JSONObject().put("speed", speed)) }) { Text("Blink") }
                            OutlinedButton(onClick = { onCommand(entry.key, "blink_stop", JSONObject()) }) { Text("Stop") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { lockTarget = entry.key }) { Text("Lock") }
                            OutlinedButton(onClick = { onCommand(entry.key, "unlock", JSONObject()) }) { Text("Unlock") }
                            OutlinedButton(onClick = { onCommand(entry.key, "reminder", JSONObject().put("text", "Saatnya berhenti bermain HP.")) }) { Text("Reminder") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(camera == "front", { camera = "front" }, label = { Text("Depan") })
                            FilterChip(camera == "back", { camera = "back" }, label = { Text("Belakang") })
                            Button(onClick = { onCommand(entry.key, "minta_foto", JSONObject().put("camera", camera)) }) { Text("Minta Foto") }
                        }
                    }
                }
            }
            item {
                if (photoBitmap != null) {
                    Text("Foto terakhir dari anak", style = MaterialTheme.typography.titleMedium)
                    Image(photoBitmap.asImageBitmap(), contentDescription = "Foto yang disetujui anak", modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp))
                }
                Text("Log perintah", style = MaterialTheme.typography.titleMedium)
                logs.take(30).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
    if (lockTarget != null) AlertDialog(onDismissRequest = { lockTarget = null }, title = { Text("Kunci layar") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(8) }, label = { Text("PIN 4–8 digit") })
            OutlinedTextField(message, { message = it.take(200) }, label = { Text("Pesan untuk anak (opsional)") })
            Text("Preview: LAYAR DIKUNCI OLEH $name")
        }
    }, confirmButton = { TextButton(onClick = {
        if (pin.length in 4..8) {
            val salt = java.util.UUID.randomUUID().toString()
            val hash = MainActivity.sha256(pin + salt)
            onCommand(lockTarget!!, "lock", JSONObject().put("pinHash", hash).put("pinSalt", salt).put("text", message.take(200)))
            lockTarget = null; pin = "1234"; message = ""
        }
    }) { Text("Kirim kunci") } }, dismissButton = { TextButton(onClick = { lockTarget = null }) { Text("Batal") } })
    if (renameOpen) AlertDialog(onDismissRequest = { renameOpen = false }, title = { Text("Ganti nama") }, text = { OutlinedTextField(newName, { newName = it }, label = { Text("Nama orang tua") }) }, confirmButton = { TextButton(onClick = { if (newName.isNotBlank()) onRename(newName); renameOpen = false }) { Text("Simpan") } })
}
