package com.eyadmkv.pantryloop.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.eyadmkv.pantryloop.BuildConfig
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** What the app knows about itself when something goes wrong. */
data class CrashInfo(
    val versionName: String,
    val versionCode: Int,
    val gitSha: String,
    val androidRelease: String,
    val sdk: Int,
    val device: String,
    val at: Instant,
)

/**
 * The text of a crash report (DEC-051).
 *
 * A person with a crash has no debugger and no way to explain a stack trace, so the
 * report has to carry everything needed to match it to a build: the version, the
 * commit it was built from, the phone, and the trace. It is a plain text file so it
 * can be read, pasted into a message, or attached to one.
 *
 * Formatting is separated from writing so it can be tested without a crash.
 */
object CrashReport {

    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC)

    fun format(info: CrashInfo, thread: Thread, error: Throwable): String = buildString {
        appendLine("Pantry Loop crash report")
        appendLine("When: ${stamp.format(info.at)}")
        appendLine("Version: ${info.versionName} (build ${info.versionCode})")
        appendLine("Commit: ${info.gitSha}")
        appendLine("Android: ${info.androidRelease} (API ${info.sdk})")
        appendLine("Device: ${info.device}")
        appendLine("Thread: ${thread.name}")
        appendLine()
        appendLine("What happened:")

        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 8) {
            if (depth > 0) appendLine()
            appendLine(if (depth == 0) describe(current) else "Caused by: ${describe(current)}")
            current.stackTrace.forEach { frame -> appendLine("    at $frame") }
            current = current.cause?.takeIf { it !== current }
            depth++
        }

        appendLine()
        appendLine("Nothing leaves the phone unless this file is sent by hand.")
    }

    /** The class and message, without the JVM printing "null" for a message-less throwable. */
    private fun describe(error: Throwable): String {
        val message = error.message?.takeIf { it.isNotBlank() }
        return if (message == null) error.javaClass.name else "${error.javaClass.name}: $message"
    }
}

/**
 * Keeps the last uncaught exception in a file the app can share.
 *
 * Two rules: writing the file must never itself throw, because it runs while the app
 * is already dying; and the crash must still be handed to whoever was handling it
 * before, so this changes what is kept, not what happens.
 */
object CrashLog {

    private const val DIR = "crash"
    private const val FILE = "last-crash.txt"

    fun file(context: Context): File = File(File(context.cacheDir, DIR), FILE)

    fun hasReport(context: Context): Boolean = runCatching { file(context).isFile }.getOrDefault(false)

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val text = CrashReport.format(info(app), thread, error)
                val target = file(app)
                target.parentFile?.mkdirs()
                target.writeText(text)
                // Also into Downloads, where a person can find and send it with the
                // app never opening again (DEC-051). Android 10 and up needs no
                // permission for this; below 10 the cache copy is the only one.
                publishToDownloads(app, text)
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    private fun publishToDownloads(context: Context, text: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val resolver = context.contentResolver
        runCatching {
            resolver.delete(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                arrayOf(DOWNLOAD_NAME),
            )
        }
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, DOWNLOAD_NAME)
            put(MediaStore.Downloads.MIME_TYPE, "text/plain")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
        resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
    }

    private const val DOWNLOAD_NAME = "pantry-loop-crash.txt"

    private fun info(context: Context): CrashInfo = CrashInfo(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        gitSha = BuildConfig.GIT_SHA,
        androidRelease = Build.VERSION.RELEASE.orEmpty(),
        sdk = Build.VERSION.SDK_INT,
        device = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        at = Instant.now(),
    )
}
