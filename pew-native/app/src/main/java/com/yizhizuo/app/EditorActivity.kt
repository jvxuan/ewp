package com.yizhizuo.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class EditorActivity : AppCompatActivity() {

    private lateinit var repository: ItemRepository
    private var existing: ItemEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)

        repository = ItemRepository(AppDb.get(this).itemDao())

        val titleInput = findViewById<EditText>(R.id.input_title)
        val bodyInput = findViewById<EditText>(R.id.input_body)
        val categoryInput = findViewById<EditText>(R.id.input_category)
        val pinnedSwitch = findViewById<Switch>(R.id.switch_pinned)
        val kind = intent.getStringExtra(EXTRA_KIND) ?: MainActivity.KIND_TODO
        val itemId = intent.getStringExtra(EXTRA_ID)
        val presetCategory = intent.getStringExtra(EXTRA_CATEGORY)

        if (itemId != null) {
            lifecycleScope.launch {
                existing = repository.findById(itemId)
                existing?.let {
                    titleInput.setText(it.title)
                    bodyInput.setText(it.body)
                    categoryInput.setText(it.category)
                    pinnedSwitch.isChecked = it.pinned
                }
            }
        } else if (!presetCategory.isNullOrBlank() && presetCategory != MainActivity.ALL_CAT) {
            categoryInput.setText(presetCategory)
        }

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            val title = titleInput.text.toString().trim()
            val body = bodyInput.text.toString().trim()
            if (title.isBlank() && body.isBlank()) {
                Toast.makeText(this, R.string.empty, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                repository.save(
                    existing = existing,
                    kind = kind,
                    title = title,
                    body = body,
                    category = categoryInput.text.toString().trim(),
                    pinned = pinnedSwitch.isChecked
                )
                Toast.makeText(this@EditorActivity, R.string.toast_saved, Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        findViewById<Button>(R.id.btn_delete).setOnClickListener {
            lifecycleScope.launch {
                existing?.let { repository.softDelete(it.id) }
                Toast.makeText(this@EditorActivity, R.string.toast_deleted, Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_CATEGORY = "extra_category"
    }
}
