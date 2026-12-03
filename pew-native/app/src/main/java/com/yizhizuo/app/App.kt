package com.yizhizuo.app

import android.app.Application
import android.content.Context
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
        MainScope().launch {
            LangPrefs.current = PrefsStore.loadLang(this@App)
            if (PrefsStore.hasConsent(this@App)) {
                val installed = PrefsStore.isInstalled(this@App)
                Analytics.track(this@App, if (installed) "launch" else "install")
                PrefsStore.markInstalled(this@App)
            }
        }
    }

    /** 未捕获异常落盘到 filesDir/crash.txt，便于无设备环境下取证；随后转默认处理器。 */
    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val trace = android.util.Log.getStackTraceString(throwable)
                filesDir.resolve("crash.txt").writeText(
                    "thread=${thread.name}\n$trace",
                    Charsets.UTF_8
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        fun versionName(context: Context): String = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (_: Exception) {
            ""
        }
    }
}
