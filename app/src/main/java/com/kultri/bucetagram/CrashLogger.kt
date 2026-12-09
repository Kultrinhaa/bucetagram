package com.kultri.bucetagram

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {
    private const val FILE_NAME = "crash.log"
    private const val MAX_BYTES = 256 * 1024L

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) {
            return
        }
        installed = true
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrash(appContext, thread, throwable) }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun logFile(context: Context): File {
        val directory = context.getExternalFilesDir(null) ?: context.filesDir
        return File(directory, FILE_NAME)
    }

    private fun writeCrash(context: Context, thread: Thread, throwable: Throwable) {
        val file = logFile(context)
        file.parentFile?.mkdirs()
        synchronized(this) {
            if (file.length() > MAX_BYTES) {
                file.writeText("")
            }
            val timestamp = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss.SSS",
                Locale.US,
            ).format(Date())
            val entry = buildString {
                appendLine("=== $timestamp ===")
                appendLine("thread: ${thread.name}")
                appendLine(
                    "device: ${Build.MANUFACTURER} ${Build.MODEL} / " +
                        "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
                )
                appendLine("app: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine()
                appendLine(throwable.stackTraceToString())
                appendLine()
            }
            file.appendText(entry)
        }
    }
}
