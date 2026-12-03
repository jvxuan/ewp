package com.yizhizuo.app

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        list = findViewById(R.id.settings_list)
        findViewById<android.widget.ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        addRow(R.string.setting_language) { comingSoon() }
        addRow(R.string.setting_navOrder) { comingSoon() }
        addRow(R.string.setting_backup) {
            startActivity(Intent(this, BackupActivity::class.java))
        }
        addRow(R.string.setting_trash) {
            startActivity(Intent(this, TrashActivity::class.java))
        }
        addRow(R.string.setting_sponsor) { comingSoon() }
        addRow(R.string.setting_privacy) { comingSoon() }
        addRow(R.string.setting_about) {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    private fun addRow(labelRes: Int, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = getDrawable(R.drawable.input_box)
            val hPad = dp(16)
            setPadding(hPad, dp(14), hPad, dp(14))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(10)
            layoutParams = lp
            setOnClickListener { action() }
        }
        val label = TextView(this).apply {
            text = getString(labelRes)
            textSize = 14f
            setTextColor(getColor(R.color.text))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val arrow = ImageView(this).apply {
            setImageResource(R.drawable.ic_arrow_down)
            rotation = -90f
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
        }
        row.addView(label)
        row.addView(arrow)
        list.addView(row)
    }

    private fun comingSoon() =
        Toast.makeText(this, R.string.common_coming_soon, Toast.LENGTH_SHORT).show()

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()
}
