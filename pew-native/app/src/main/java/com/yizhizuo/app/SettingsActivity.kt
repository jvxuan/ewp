package com.yizhizuo.app

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class SettingsActivity : BaseActivity() {

    private lateinit var list: LinearLayout
    private lateinit var repository: ItemRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        repository = ItemRepository(AppDb.get(this).itemDao(), AppDb.get(this).catMetaDao())
        list = findViewById(R.id.settings_list)
        findViewById<android.widget.ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        addRow(R.drawable.ic_set_language, R.string.setting_language) { showLangPicker() }
        addRow(R.drawable.ic_set_navorder, R.string.setting_navOrder) { showNavOrderPicker() }
        addRow(R.drawable.ic_set_backup, R.string.setting_backup) {
            startActivity(Intent(this, BackupActivity::class.java))
        }
        addRow(R.drawable.ic_set_trash, R.string.setting_trash) {
            startActivity(Intent(this, TrashActivity::class.java))
        }
        addRow(R.drawable.ic_set_trash, R.string.setting_clear_all) { confirmClearAll() }
        addRow(R.drawable.ic_set_sponsor, R.string.setting_sponsor) {
            startActivity(Intent(this, SponsorActivity::class.java))
        }
        addRow(R.drawable.ic_set_privacy, R.string.setting_privacy) {
            startActivity(Intent(this, PrivacyActivity::class.java))
        }
        addRow(R.drawable.ic_set_about, R.string.setting_about) {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    private fun confirmClearAll() {
        AlertDialog.Builder(this)
            .setTitle(R.string.setting_clear_all)
            .setMessage(R.string.clear_msg)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    repository.clearAll()
                    Toast.makeText(this@SettingsActivity, R.string.toast_deleted, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showLangPicker() {
        val keys = listOf(LangPrefs.KEY_SYSTEM, LangPrefs.KEY_ZH, LangPrefs.KEY_ZH_TW, LangPrefs.KEY_EN)
        val labels = listOf(
            getString(R.string.lang_system), getString(R.string.lang_zh),
            getString(R.string.lang_zh_tw), getString(R.string.lang_en)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.setting_language)
            .setItems(labels.toTypedArray()) { _, which ->
                val chosen = keys[which]
                lifecycleScope.launch {
                    PrefsStore.saveLang(this@SettingsActivity, chosen)
                    LangPrefs.current = chosen
                    recreate()
                }
            }
            .show()
    }

    private fun navLabel(key: String): String = when (key) {
        "note" -> getString(R.string.nav_note)
        "work" -> getString(R.string.nav_work)
        else -> getString(R.string.nav_todo)
    }

    private fun showNavOrderPicker() {
        lifecycleScope.launch {
            val keys = PrefsStore.loadNavOrder(this@SettingsActivity).toMutableList()
            val dialog = android.app.Dialog(this@SettingsActivity)
            dialog.setContentView(R.layout.nav_order_dialog)
            val list = dialog.findViewById<LinearLayout>(R.id.no_list)

            renderNavOrderRows(list, keys)

            dialog.findViewById<Button>(R.id.no_done).setOnClickListener {
                lifecycleScope.launch {
                    PrefsStore.saveNavOrder(this@SettingsActivity, keys)
                }
                dialog.dismiss()
            }
            dialog.show()
        }
    }

    private fun renderNavOrderRows(list: LinearLayout, keys: MutableList<String>) {
        list.removeAllViews()
        keys.forEachIndexed { idx, key ->
            val row = LayoutInflater.from(this).inflate(R.layout.cm_item, list, false)
            row.findViewById<TextView>(R.id.cm_name).text = navLabel(key)
            row.findViewById<ImageButton>(R.id.cm_up).isEnabled = idx > 0
            row.findViewById<ImageButton>(R.id.cm_down).isEnabled = idx < keys.size - 1
            row.findViewById<ImageButton>(R.id.cm_up).setOnClickListener { moveNavItem(keys, list, idx, -1) }
            row.findViewById<ImageButton>(R.id.cm_down).setOnClickListener { moveNavItem(keys, list, idx, 1) }
            list.addView(row)
        }
    }

    private fun moveNavItem(keys: MutableList<String>, list: LinearLayout, idx: Int, dir: Int) {
        val j = idx + dir
        if (j < 0 || j >= keys.size) return
        val t = keys[idx]; keys[idx] = keys[j]; keys[j] = t
        renderNavOrderRows(list, keys)
    }

    private fun addRow(iconRes: Int, labelRes: Int, action: () -> Unit) {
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
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply {
                marginEnd = dp(8)
            }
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
        row.addView(icon)
        row.addView(label)
        row.addView(arrow)
        list.addView(row)
    }

    private fun comingSoon() =
        Toast.makeText(this, R.string.common_coming_soon, Toast.LENGTH_SHORT).show()

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()
}
