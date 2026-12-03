package com.yizhizuo.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TrashActivity : BaseActivity() {

    private lateinit var repository: ItemRepository
    private lateinit var adapter: TrashAdapter
    private lateinit var emptyView: View
    private var currentKind: String = MainActivity.KIND_TODO
    private var collectJob: Job? = null

    private val kinds = listOf(
        MainActivity.KIND_TODO to R.string.nav_todo,
        MainActivity.KIND_NOTE to R.string.nav_note,
        MainActivity.KIND_WORK to R.string.nav_work
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_trash)

        repository = ItemRepository(AppDb.get(this).itemDao(), AppDb.get(this).catMetaDao())

        val list = findViewById<RecyclerView>(R.id.trash_list)
        list.layoutManager = LinearLayoutManager(this)
        adapter = TrashAdapter(
            onRestore = { item ->
                lifecycleScope.launch {
                    repository.restore(item)
                    Toast.makeText(this@TrashActivity, R.string.toast_restored, Toast.LENGTH_SHORT).show()
                }
            },
            onForever = { item -> confirmForever(item) }
        )
        list.adapter = adapter
        emptyView = findViewById(R.id.empty_view)

        findViewById<android.widget.ImageButton>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.btn_empty).setOnClickListener { confirmEmptyTrash() }

        renderChips()
        refresh()
    }

    private fun renderChips() {
        val bar = findViewById<LinearLayout>(R.id.chip_bar)
        bar.removeAllViews()
        kinds.forEach { (kind, labelRes) ->
            val tv = TextView(this).apply {
                setText(labelRes)
                textSize = 13f
                gravity = android.view.Gravity.CENTER
                val pad = (10 * resources.displayMetrics.density).toInt()
                setPadding(pad, 10, pad, 10)
                setOnClickListener {
                    currentKind = kind
                    renderChips(); refresh()
                }
                if (kind == currentKind) {
                    setBackgroundResource(R.drawable.chip_selected)
                    setTextColor(getColor(R.color.panel))
                } else {
                    setBackgroundResource(R.drawable.chip_normal)
                    setTextColor(getColor(R.color.muted))
                }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.marginEnd = 8
            bar.addView(tv, lp)
        }
    }

    private fun refresh() {
        collectJob?.cancel()
        collectJob = lifecycleScope.launch {
            repository.observeTrash(currentKind).collectLatest { rows ->
                adapter.submit(rows)
                emptyView.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun confirmForever(item: ItemEntity) {
        AlertDialog.Builder(this)
            .setTitle(R.string.trash_forever)
            .setMessage(R.string.trash_forever_msg)
            .setPositiveButton(R.string.trash_forever) { _, _ ->
                lifecycleScope.launch {
                    repository.hardDelete(item)
                    Toast.makeText(this@TrashActivity, R.string.toast_deleted, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmEmptyTrash() {
        AlertDialog.Builder(this)
            .setTitle(R.string.trash_empty_bin)
            .setMessage(R.string.trash_empty_msg)
            .setPositiveButton(R.string.trash_empty_bin) { _, _ ->
                lifecycleScope.launch {
                    repository.emptyTrash(currentKind)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    class TrashAdapter(
        private val onRestore: (ItemEntity) -> Unit,
        private val onForever: (ItemEntity) -> Unit
    ) : RecyclerView.Adapter<TrashAdapter.VH>() {

        private val items = mutableListOf<ItemEntity>()

        fun submit(list: List<ItemEntity>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.trash_title)
            val body: TextView = view.findViewById(R.id.trash_body)
            val restore: Button = view.findViewById(R.id.btn_restore)
            val forever: Button = view.findViewById(R.id.btn_forever)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.trash_row, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.title.text = item.title.ifBlank { item.body }.ifBlank {
                holder.itemView.context.getString(R.string.card_untitled)
            }
            holder.body.text = item.body
            holder.body.visibility = if (item.body.isBlank()) View.GONE else View.VISIBLE
            holder.restore.setOnClickListener { onRestore(item) }
            holder.forever.setOnClickListener { onForever(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
