package com.yizhizuo.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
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
        }

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            lifecycleScope.launch {
                repository.save(
                    existing = existing,
                    kind = kind,
                    title = titleInput.text.toString().trim(),
                    body = bodyInput.text.toString().trim(),
                    category = categoryInput.text.toString().trim(),
                    pinned = pinnedSwitch.isChecked
                )
                finish()
            }
        }

        findViewById<Button>(R.id.btn_delete).setOnClickListener {
            lifecycleScope.launch {
                existing?.let { repository.softDelete(it.id) }
                finish()
            }
        }

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_KIND = "extra_kind"
    }
}
