package com.yizhizuo.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var repository: ItemRepository
    private lateinit var adapter: ItemAdapter
    private var currentKind: String = KIND_TODO

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = ItemRepository(AppDb.get(this).itemDao())

        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        adapter = ItemAdapter { item ->
            startActivity(
                Intent(this, EditorActivity::class.java)
                    .putExtra(EditorActivity.EXTRA_ID, item.id)
                    .putExtra(EditorActivity.EXTRA_KIND, item.kind)
            )
        }
        list.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fab_add).setOnClickListener {
            startActivity(
                Intent(this, EditorActivity::class.java)
                    .putExtra(EditorActivity.EXTRA_KIND, currentKind)
            )
        }

        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        nav.setOnItemSelectedListener { item ->
            currentKind = when (item.itemId) {
                R.id.nav_todo -> KIND_TODO
                R.id.nav_note -> KIND_NOTE
                R.id.nav_work -> KIND_WORK
                else -> KIND_TODO
            }
            refresh()
            true
        }

        refresh()
    }

    private fun refresh() {
        lifecycleScope.launch {
            repository.observe(currentKind).collectLatest { list ->
                adapter.submit(list)
            }
        }
    }

    companion object {
        const val KIND_TODO = "todo"
        const val KIND_NOTE = "note"
        const val KIND_WORK = "work"
    }
}
