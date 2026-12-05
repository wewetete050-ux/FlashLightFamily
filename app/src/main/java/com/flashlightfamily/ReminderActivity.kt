package com.flashlightfamily

import android.content.Context
import android.os.Bundle
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class ReminderActivity : ComponentActivity() {
    companion object {
        fun showReminder(context: Context) {
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(android.app.NotificationChannel("family_reminder", "Pengingat keluarga", android.app.NotificationManager.IMPORTANCE_HIGH))
            val open = android.content.Intent(context, ReminderActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = android.app.PendingIntent.getActivity(context, 44, open, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
            val n = androidx.core.app.NotificationCompat.Builder(context, "family_reminder").setSmallIcon(R.drawable.ic_notification).setContentTitle("Pengingat dari keluarga").setContentText(Preferences.get(context, "reminder_text")).setPriority(androidx.core.app.NotificationCompat.PRIORITY_MAX).setCategory(androidx.core.app.NotificationCompat.CATEGORY_REMINDER).setFullScreenIntent(pi, true).setContentIntent(pi).setAutoCancel(true).build()
            nm.notify(45, n)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 180, 250, 180, 250), -1)) else vibrator.vibrate(longArrayOf(0,250,180,250,180,250), -1)
        setContent { MaterialTheme { Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Pengingat", style = MaterialTheme.typography.headlineLarge)
            Text(Preferences.get(this@ReminderActivity, "reminder_text"), Modifier.padding(24.dp), style = MaterialTheme.typography.titleLarge)
            Button(onClick = { finish() }) { Text("Oke mengerti") }
        } } }
    }
}
