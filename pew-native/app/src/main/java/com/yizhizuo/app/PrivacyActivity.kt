package com.yizhizuo.app

import android.os.Bundle
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class PrivacyActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy)

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        findViewById<LinearLayout>(R.id.privacy_policy_row)?.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.setting_privacy)
                .setMessage(R.string.privacy_summary)
                .setPositiveButton(R.string.confirm, null)
                .show()
        }

        val switch = findViewById<SwitchCompat>(R.id.analytics_switch)
        lifecycleScope.launch {
            switch.isChecked = !PrefsStore.analyticsOptedOut(this@PrivacyActivity)
        }
        switch.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch {
                PrefsStore.setAnalyticsOptedOut(this@PrivacyActivity, !checked)
                Toast.makeText(
                    this@PrivacyActivity,
                    if (checked) R.string.analytics_toast_on else R.string.analytics_toast_off,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
