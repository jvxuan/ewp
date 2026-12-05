package com.yizhizuo.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class EditorActivity : BaseActivity() {

    private lateinit var repository: ItemRepository
    private var existing: ItemEntity? = null
    private var selectedCat: String? = null
    private lateinit var catName: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_editor)

            repository = ItemRepository(AppDb.get(this).itemDao(), AppDb.get(this).catMetaDao())

            val titleInput = findViewById<EditText>(R.id.input_title)
            val bodyInput = findViewById<EditText>(R.id.input_body)
            val picker = findViewById<LinearLayout>(R.id.cat_picker)
            catName = findViewById(R.id.cat_picker_name)
            val pinnedSwitch = findViewById<CheckBox>(R.id.check_pinned)
            val kind = intent.getStringExtra(EXTRA_KIND) ?: MainActivity.KIND_TODO

            if (kind == MainActivity.KIND_TODO) {
                bodyInput.setTextSize(14f)
                bodyInput.setTextColor(ContextCompat.getColor(this, R.color.muted))
            } else {
                bodyInput.setTextSize(15f)
                bodyInput.setTextColor(ContextCompat.getColor(this, R.color.text))
            }
            val itemId = intent.getStringExtra(EXTRA_ID)
            val presetCategory = intent.getStringExtra(EXTRA_CATEGORY)

            val btnDelete = findViewById<Button>(R.id.btn_delete)
            // 新增记录尚无对象可删，底部不显示删除按钮
            btnDelete.visibility = if (itemId != null) View.VISIBLE else View.GONE

            if (itemId != null) {
                lifecycleScope.launch {
                    existing = repository.findById(itemId)
                    existing?.let {
                        titleInput.setText(it.title)
                        bodyInput.setText(it.body)
                        selectedCat = it.category
                        refreshCatLabel()
                        pinnedSwitch.isChecked = it.pinned
                    }
                }
            } else if (!presetCategory.isNullOrBlank() && presetCategory != MainActivity.ALL_CAT) {
                selectedCat = presetCategory
                refreshCatLabel()
            } else {
                selectedCat = ItemRepository.presetCats(kind).firstOrNull()
                refreshCatLabel()
            }

            picker.setOnClickListener { openCatPicker(kind) }

            findViewById<Button>(R.id.btn_save).setOnClickListener {
                val title = titleInput.text.toString().trim()
                val body = bodyInput.text.toString().trim()
                val empty = if (kind == MainActivity.KIND_TODO) title.isBlank() else (title.isBlank() && body.isBlank())
                if (empty) {
                    Toast.makeText(this, R.string.empty, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                lifecycleScope.launch {
                    repository.save(
                        existing = existing,
                        kind = kind,
                        title = title,
                        body = body,
                        category = selectedCat ?: ItemRepository.presetCats(kind).firstOrNull() ?: "",
                        pinned = pinnedSwitch.isChecked
                    )
                    Toast.makeText(this@EditorActivity, R.string.toast_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }

            findViewById<Button>(R.id.btn_delete).setOnClickListener {
                val target = existing
                if (target == null) { finish(); return@setOnClickListener }
                val titleRes = when (kind) {
                    MainActivity.KIND_NOTE -> R.string.modal_del_note
                    MainActivity.KIND_WORK -> R.string.modal_del_work
                    else -> R.string.modal_del_todo
                }
                val dlg = android.app.Dialog(this)
                dlg.setContentView(R.layout.dialog_modal)
                dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0x00000000))
                dlg.window?.setLayout(
                    android.view.WindowManager.LayoutParams.MATCH_PARENT,
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT
                )
                dlg.window?.attributes?.horizontalMargin = 0.10f
                val title = dlg.findViewById<TextView>(R.id.modal_title)
                val msg = dlg.findViewById<TextView>(R.id.modal_msg)
                val cancel = dlg.findViewById<Button>(R.id.modal_cancel)
                val ok = dlg.findViewById<Button>(R.id.modal_ok)
                val close = dlg.findViewById<ImageButton>(R.id.modal_close)
                title.setText(titleRes)
                msg.visibility = android.view.View.VISIBLE
                msg.setText(R.string.modal_del_confirm)
                ok.setText(R.string.delete)
                ok.background = getDrawable(R.drawable.btn_danger)
                ok.setTextColor(getColor(R.color.panel))
                close.visibility = View.VISIBLE
                close.setOnClickListener { dlg.dismiss() }
                cancel.visibility = View.GONE
                ok.setOnClickListener {
                    lifecycleScope.launch {
                        repository.softDelete(target.id)
                        Toast.makeText(this@EditorActivity, R.string.toast_deleted, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    dlg.dismiss()
                }
                dlg.show()
            }

            findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }
        } catch (t: Throwable) {
            CrashReport.showDialog(this, t)
        }
    }

    private fun refreshCatLabel() {
        selectedCat?.let { catName.text = CatLabels.label(this, it) }
    }

    private fun openCatPicker(kind: String) {
        lifecycleScope.launch {
            val candidates = repository.orderedCatPool(kind)
            val dlg = android.app.Dialog(this@EditorActivity)
            dlg.setContentView(R.layout.cat_picker_dialog)
            dlg.setCanceledOnTouchOutside(true)
            dlg.window?.apply {
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                val lp = attributes
                lp.width = android.view.WindowManager.LayoutParams.MATCH_PARENT
                lp.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT
                lp.gravity = android.view.Gravity.BOTTOM
                attributes = lp
            }
            val list = dlg.findViewById<LinearLayout>(R.id.cp_list)
            candidates.forEach { c ->
                val row = LayoutInflater.from(this@EditorActivity)
                    .inflate(R.layout.cp_item, list, false)
                row.findViewById<TextView>(R.id.cp_name).text = CatLabels.label(this@EditorActivity, c)
                val active = c == selectedCat
                row.background = getDrawable(
                    if (active) R.drawable.cp_item_bg_active else R.drawable.cm_item_bg
                )
                row.findViewById<ImageView>(R.id.cp_check).visibility =
                    if (active) View.VISIBLE else View.GONE
                row.setOnClickListener {
                    selectedCat = c
                    refreshCatLabel()
                    dlg.dismiss()
                }
                list.addView(row)
            }
            dlg.findViewById<Button>(R.id.cp_close).setOnClickListener { dlg.dismiss() }
            dlg.findViewById<ImageButton>(R.id.cp_dismiss).setOnClickListener { dlg.dismiss() }
            dlg.show()
        }
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_CATEGORY = "extra_category"
    }
}
