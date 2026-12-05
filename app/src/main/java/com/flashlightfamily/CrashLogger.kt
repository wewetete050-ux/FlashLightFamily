package com.flashlightfamily

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {
    fun install(context: Context) {
        val appContext = context.applicationContext
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val log = "==== CRASH at $time ====\nThread: ${thread.name}\n\n${sw}\n\n"
                val dir = appContext.getExternalFilesDir(null)
                if (dir != null) {
                    File(dir, "crash.log").appendText(log)
                }
            } catch (_: Throwable) { }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
