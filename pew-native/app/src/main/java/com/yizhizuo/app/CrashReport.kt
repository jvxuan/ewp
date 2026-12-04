package com.yizhizuo.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import androidx.appcompat.app.AlertDialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 崩溃取证：把栈写入 filesDir/crash.txt，并弹窗展示 + 复制，便于无设备环境定位。 */
object CrashReport {

    fun record(context: Context, throwable: Throwable): String {
        val trace = Log.getStackTraceString(throwable)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val body = "\n===== $stamp =====\n$trace\n"
        runCatching {
            listOfNotNull(
                File(context.filesDir, "crash.txt"),
                context.getExternalFilesDir(null)?.let { File(it, "crash.txt") }
            ).forEach { file ->
                val existing = if (file.exists()) file.readText(Charsets.UTF_8) else ""
                file.writeText("$existing$body", Charsets.UTF_8)
            }
        }
        return trace
    }

    fun showDialog(context: Context, throwable: Throwable) {
        val trace = record(context, throwable)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        AlertDialog.Builder(context)
            .setTitle(R.string.crash_title)
            .setMessage(trace.take(2000))
            .setPositiveButton(R.string.copy) { _, _ ->
                clipboard.setPrimaryClip(ClipData.newPlainText("crash", trace))
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
