package com.yizhizuo.app

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        findViewById<TextView>(R.id.about_desc).text = getString(R.string.about_desc)
        findViewById<TextView>(R.id.about_meta).text = getString(R.string.about_meta)

        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (_: Exception) { "" }
        findViewById<TextView>(R.id.about_version).text =
            "${getString(R.string.about_version)}：$version"
    }
}
