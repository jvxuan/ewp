package com.yizhizuo.app

import android.app.Application
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        MainScope().launch {
            LangPrefs.current = PrefsStore.loadLang(this@App)
        }
    }
}
