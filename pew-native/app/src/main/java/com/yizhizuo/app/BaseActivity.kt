package com.yizhizuo.app

import android.content.Context
import androidx.appcompat.app.AppCompatActivity

/** 所有页面基类：在 attachBaseContext 注入应用内语言偏好。 */
open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LangPrefs.wrap(newBase))
    }
}
