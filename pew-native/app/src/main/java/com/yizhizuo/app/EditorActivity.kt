package com.yizhizuo.app

import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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
                val dlg = AlertDialog.Builder(this)
                    .setTitle(titleRes)
                    .setMessage(R.string.modal_del_confirm)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete) { _, _ ->
                        lifecycleScope.launch {
                            repository.softDelete(target.id)
                            Toast.makeText(this@EditorActivity, R.string.toast_deleted, Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                    .show()
                dlg.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(ContextCompat.getColor(this, R.color.danger))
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
            val labels = candidates.map { CatLabels.label(this@EditorActivity, it) }.toTypedArray()
            AlertDialog.Builder(this@EditorActivity)
                .setTitle(R.string.category)
                .setItems(labels) { _, which ->
                    selectedCat = candidates[which]
                    refreshCatLabel()
                }
                .show()
        }
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_CATEGORY = "extra_category"
    }
}
