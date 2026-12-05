package com.flashlightfamily

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun SetupScreen(onConnect: (String, String, Boolean) -> Unit) {
    var name by remember { mutableStateOf("") }; var room by remember { mutableStateOf("") }; var kid by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().padding(24.dp).then(if (MaterialTheme.shapes.medium == RectangleShape) Modifier.border(4.dp, Color.Black, RectangleShape).padding(12.dp) else Modifier), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("FlashlightFamily", style = MaterialTheme.typography.headlineMedium)
        Text("Pilih peran perangkat")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(kid, { kid = true }, label = { Text("Anak") }); FilterChip(!kid, { kid = false }, label = { Text("Orang tua") }) }
        OutlinedTextField(name, { name = it }, label = { Text("Nama Kamu") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(room, { room = it }, label = { Text("Room Code") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { if (name.isNotBlank() && room.isNotBlank()) onConnect(room, name, kid) }, modifier = Modifier.fillMaxWidth()) { Text("Hubungkan") }
        Text("Gunakan room code yang sama pada perangkat keluarga.")
    }
}

@Composable fun KidScreen(name: String, room: String, connected: Boolean, status: String, logs: List<String>, onReconnect: () -> Unit, onTorch: (String) -> Unit, onAdmin: () -> Unit, onRename: (String) -> Unit, onSettings: @Composable () -> Unit) {
    var showSettings by remember { mutableStateOf(false) }; var editedName by remember { mutableStateOf(name) }
    Column(Modifier.fillMaxSize().padding(18.dp).then(if (MaterialTheme.shapes.medium == RectangleShape) Modifier.border(4.dp, Color.Black, RectangleShape).padding(12.dp) else Modifier), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Halo, $name", style = MaterialTheme.typography.headlineSmall); TextButton({ editedName = name; showSettings = true }) { Text("Settings") } }
        Text("Aplikasi ini dipantau. Kamu sudah setuju.", color = MaterialTheme.colorScheme.primary)
        Text("Room: $room · $status")
        Button(onClick = onReconnect, modifier = Modifier.fillMaxWidth()) { Text(if (connected) "Terhubung" else "Hubungkan ulang") }
        Text("Kontrol senter", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = { onTorch("ON") }, modifier = Modifier.weight(1f)) { Text("NYALA") }; OutlinedButton(onClick = { onTorch("OFF") }, modifier = Modifier.weight(1f)) { Text("MATI") } }
        OutlinedButton(onClick = onAdmin, modifier = Modifier.fillMaxWidth()) { Text("Izinkan Device Admin") }
        Text("Log aktivitas", style = MaterialTheme.typography.titleMedium)
        LazyColumn(Modifier.weight(1f)) { items(logs) { Text(it, style = MaterialTheme.typography.bodySmall); Divider() } }
    }
    if (showSettings) AlertDialog(onDismissRequest = { showSettings = false }, title = { Text("Ganti nama") }, text = { OutlinedTextField(editedName, { editedName = it }, label = { Text("Nama") }) }, confirmButton = { TextButton(onClick = { if (editedName.isNotBlank()) onRename(editedName); showSettings = false }) { Text("Simpan") } }, dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Batal") } })
}

@Composable fun SettingsDialog(name: String, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf(name) }
    AlertDialog(onDismissRequest = {}, title = { Text("Pengaturan nama") }, text = { OutlinedTextField(value, { value = it }, label = { Text("Nama Kamu") }) }, confirmButton = { TextButton(onClick = { if (value.isNotBlank()) onSave(value) }) { Text("Simpan") } })
}
