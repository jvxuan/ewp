package com.yizhizuo.app

import android.content.ContentValues
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupActivity : AppCompatActivity() {

    private lateinit var repository: ItemRepository

    private val importPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@registerForActivityResult
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = contentResolver.openInputStream(uri)?.bufferedReader()
                        .use { it?.readText() } ?: return@withContext false
                    JSONObject(text).let { repository.importBackup(it) }
                    true
                }.getOrDefault(false)
            }
            Toast.makeText(
                this@BackupActivity,
                if (ok) R.string.backup_imported else R.string.backup_bad_file,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backup)

        repository = ItemRepository(AppDb.get(this).itemDao(), AppDb.get(this).catMetaDao())

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        findViewById<Button>(R.id.btn_export).setOnClickListener { exportBackup() }
        findViewById<Button>(R.id.btn_import).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.backup_import_title)
                .setMessage(R.string.backup_import_msg)
                .setPositiveButton(R.string.backup_import) { _, _ -> importPicker.launch(arrayOf("application/json", "application/octet-stream", "text/*")) }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun exportBackup() {
        lifecycleScope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val root = repository.exportAll()
                    val name = "notes-backup-" +
                        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".json"
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, name)
                        put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@runCatching false
                    contentResolver.openOutputStream(uri)?.use { it.write(root.toString(2).toByteArray()) }
                    true
                }.getOrDefault(false)
            }
            Toast.makeText(
                this@BackupActivity,
                if (success) R.string.backup_exported else R.string.backup_exported,
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
