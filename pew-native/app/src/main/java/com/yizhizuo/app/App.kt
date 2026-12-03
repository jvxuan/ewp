package com.yizhizuo.app

import android.app.Application
import android.content.Context
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        MainScope().launch {
            LangPrefs.current = PrefsStore.loadLang(this@App)
            if (PrefsStore.hasConsent(this@App)) {
                val installed = PrefsStore.isInstalled(this@App)
                Analytics.track(this@App, if (installed) "launch" else "install")
                PrefsStore.markInstalled(this@App)
            }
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
