package com.yizhizuo.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var repository: ItemRepository
    private lateinit var adapter: ItemAdapter
    private lateinit var emptyView: View
    private lateinit var topTitle: TextView
    private lateinit var chipBar: LinearLayout

    private var currentKind: String = KIND_TODO
    private var currentFilter: String = ALL_CAT
    private var active: List<ItemEntity> = emptyList()
    private var collectJob: Job? = null

    companion object {
        const val KIND_TODO = "todo"
        const val KIND_NOTE = "note"
        const val KIND_WORK = "work"
        const val ALL_CAT = "__all__"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = ItemRepository(AppDb.get(this).itemDao())

        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        adapter = ItemAdapter(
            onClick = { openEditor(it.id) },
            onToggleDone = { item, checked ->
                lifecycleScope.launch { repository.toggleDone(item, checked) }
            }
        )
        list.adapter = adapter

        emptyView = findViewById(R.id.empty_view)
        topTitle = findViewById(R.id.top_title)
        chipBar = findViewById(R.id.chip_bar)

        findViewById<FloatingActionButton>(R.id.fab_add).setOnClickListener {
            startActivity(
                Intent(this, EditorActivity::class.java)
                    .putExtra(EditorActivity.EXTRA_KIND, currentKind)
                    .putExtra(EditorActivity.EXTRA_CATEGORY, currentFilter)
            )
        }

        findViewById<TextView>(R.id.btn_trash).setOnClickListener {
            startActivity(Intent(this, TrashActivity::class.java))
        }

        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        nav.setOnItemSelectedListener { item ->
            currentKind = when (item.itemId) {
                R.id.nav_todo -> KIND_TODO
                R.id.nav_note -> KIND_NOTE
                R.id.nav_work -> KIND_WORK
                else -> KIND_TODO
            }
            currentFilter = ALL_CAT
            applyTitle()
            refresh()
            true
        }

        applyTitle()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { repository.pruneExpiredDone() }
    }

    private fun applyTitle() {
        topTitle.setText(
            when (currentKind) {
                KIND_NOTE -> R.string.nav_note
                KIND_WORK -> R.string.nav_work
                else -> R.string.nav_todo
            }
        )
    }

    private fun refresh() {
        collectJob?.cancel()
        collectJob = lifecycleScope.launch {
            repository.observeActive(currentKind).collectLatest { rows ->
                active = rows
                renderChips()
                renderList()
            }
        }
    }

    /** 分类 chips：标配在前，现有条目反推的自定义分类在后。 */
    private fun renderChips() {
        chipBar.removeAllViews()
        val preset = ItemRepository.presetCats(currentKind)
        val existing = active.map { it.category }.filter { it.isNotBlank() }.distinct()
        val cats = LinkedHashSet<String>().apply { addAll(preset); addAll(existing) }

        addChip(getString(R.string.cat_all), currentFilter == ALL_CAT) {
            currentFilter = ALL_CAT
            renderChips(); renderList()
        }
        cats.forEach { c ->
            addChip(CatLabels.label(this, c), currentFilter == c) {
                currentFilter = c
                renderChips(); renderList()
            }
        }
    }

    private fun addChip(label: String, selected: Boolean, onClick: () -> Unit) {
        val btn = Button(this).apply {
            text = label
            textSize = 13f
            minHeight = 32
            minWidth = 0
            elevation = 0f
            setOnClickListener { onClick() }
            val pad = (10 * resources.displayMetrics.density).toInt()
            setPadding(pad, 6, pad, 6)
            if (selected) {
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
        chipBar.addView(btn, lp)
    }

    /** 总览：每分类取排序后首条（且该分类存在未完成）；具体分类：展示该分类全部。 */
    private fun visibleRows(): List<ItemEntity> {
        if (currentFilter != ALL_CAT) {
            return active.filter { it.category == currentFilter }
        }
        val byCat = active.groupBy { it.category.ifBlank { getString(R.string.cat_uncat) } }
        val rows = mutableListOf<ItemEntity>()
        byCat.forEach { (_, arr) ->
            val sorted = arr.sortedWith(Comparator { a, b -> sortCmp(a, b) })
            if (arr.any { !it.done }) rows.add(sorted.first())
        }
        return rows
    }

    private fun renderList() {
        val rows = visibleRows()
        adapter.submit(rows)
        emptyView.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openEditor(id: String?) {
        val intent = Intent(this, EditorActivity::class.java).putExtra(EditorActivity.EXTRA_KIND, currentKind)
        if (!id.isNullOrBlank()) intent.putExtra(EditorActivity.EXTRA_ID, id)
        startActivity(intent)
    }

    private fun sortCmp(a: ItemEntity, b: ItemEntity): Int {
        if (a.done != b.done) return if (a.done) 1 else -1
        if (a.pinned != b.pinned) return if (b.pinned) 1 else -1
        if (a.sortOrder != b.sortOrder) return a.sortOrder - b.sortOrder
        return b.updatedAt.compareTo(a.updatedAt)
    }
}
